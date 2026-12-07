package tn.tp.dev.requestservice.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.tp.dev.requestservice.client.DonorClient;
import tn.tp.dev.requestservice.dto.DonorEligibility;
import tn.tp.dev.requestservice.dto.PledgeResponse;
import tn.tp.dev.requestservice.dto.RequestResponse;
import tn.tp.dev.requestservice.exception.ApiException;
import tn.tp.dev.requestservice.messaging.EventPublisher;
import tn.tp.dev.requestservice.messaging.KafkaConfig;
import tn.tp.dev.requestservice.messaging.NotificationSender;
import tn.tp.dev.requestservice.model.*;
import tn.tp.dev.requestservice.repository.BloodRequestRepository;
import tn.tp.dev.requestservice.repository.PledgeRepository;
import tn.tp.dev.requestservice.security.CurrentUser;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Pledges, confirmations, no-shows and closing (step 10). */
@Service
public class PledgeService {

    @Autowired
    private BloodRequestRepository requestRepository;

    @Autowired
    private PledgeRepository pledgeRepository;

    @Autowired
    private DonorClient donorClient;

    @Autowired
    private EventPublisher eventPublisher;

    @Autowired
    private NotificationSender notificationSender;

    @Autowired
    private RequestService requestService;

    // ------------------------------------------------------------------ donor

    @Transactional
    public PledgeResponse pledge(Long requestId, String token) {
        if (!CurrentUser.role().equals("DONOR")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only a donor can pledge");
        }
        BloodRequest need = findNeed(requestId);
        Long donorId = CurrentUser.id();

        // the 4 checks of step 10, each one -> 409
        if (need.getStatus() != RequestStatus.OPEN || need.getDeadline().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "This need is closed");
        }
        if (pledgeRepository.existsByDonorIdAndStatus(donorId, PledgeStatus.PLEDGED)) {
            throw new ApiException(HttpStatus.CONFLICT, "ACTIVE_PLEDGE: you already have an active pledge");
        }
        DonorEligibility e = donorClient.checkEligibility(donorId, token);
        if (!e.eligible()) {
            throw new ApiException(HttpStatus.CONFLICT, "Not eligible: " + String.join(", ", e.reasons()));
        }
        BloodType donorType = BloodType.valueOf(e.bloodType());
        if (!need.getBloodType().canReceiveFrom(donorType)) {
            throw new ApiException(HttpStatus.CONFLICT, "Blood type " + donorType + " cannot give to " + need.getBloodType());
        }

        Pledge p = new Pledge();
        p.setRequestId(requestId);
        p.setDonorId(donorId);
        p.setDonorFirstName(e.firstName());
        p.setDonorEmail(e.email());
        p.setDonorBloodType(donorType);
        p.setStatus(PledgeStatus.PLEDGED);
        p.setCreatedAt(Instant.now());
        p = pledgeRepository.save(p);

        publishPledgeEvent("DonorPledged", p);
        publishProgress(need);

        Map<String, String> params = new HashMap<>();
        params.put("donorFirstName", p.getDonorFirstName());
        params.put("bloodType", p.getDonorBloodType().name());
        params.put("requestId", String.valueOf(requestId));
        params.put("unitsPledged", String.valueOf(count(requestId, PledgeStatus.PLEDGED)));
        params.put("unitsNeeded", String.valueOf(need.getUnitsNeeded()));
        notificationSender.send("notify.hospital.pledge", need.getHospitalId(), need.getHospitalEmail(),
                need.getHospitalName(), params);

        return PledgeResponse.from(p);
    }

    @Transactional
    public void cancelMyPledge(Long requestId) {
        if (!CurrentUser.role().equals("DONOR")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only a donor can cancel a pledge");
        }
        BloodRequest need = findNeed(requestId);
        Pledge p = pledgeRepository.findByRequestIdAndDonorIdAndStatus(requestId, CurrentUser.id(), PledgeStatus.PLEDGED)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "You have no active pledge on need " + requestId));
        p.setStatus(PledgeStatus.CANCELLED);
        pledgeRepository.save(p);

        publishPledgeEvent("PledgeCancelled", p);
        publishProgress(need);
    }

    // ------------------------------------------------------------------ hospital

    @Transactional
    public RequestResponse confirm(Long requestId, Long pledgeId) {
        BloodRequest need = findMyNeed(requestId);
        Pledge p = findActivePledge(requestId, pledgeId);
        p.setStatus(PledgeStatus.CONFIRMED);
        pledgeRepository.save(p);
        Instant now = Instant.now();

        // B's donor-service listens to this: it starts the donor's cooldown
        Map<String, Object> donation = new HashMap<>();
        donation.put("donationId", p.getId());
        donation.put("donorId", p.getDonorId());
        donation.put("requestId", requestId);
        donation.put("hospitalId", need.getHospitalId());
        donation.put("hospitalName", need.getHospitalName());
        donation.put("bloodType", p.getDonorBloodType().name());
        donation.put("donatedAt", now);
        eventPublisher.publish(KafkaConfig.DONATIONS, p.getDonorId(), "DonationConfirmed", donation);
        publishProgress(need);

        Map<String, String> params = new HashMap<>();
        params.put("hospitalName", need.getHospitalName());
        params.put("donatedAt", now.toString());
        notificationSender.send("notify.donor.thanks", p.getDonorId(), p.getDonorEmail(), p.getDonorFirstName(), params);

        // enough confirmed donations -> FULFILLED
        if (count(requestId, PledgeStatus.CONFIRMED) >= need.getUnitsNeeded()) {
            close(need, RequestStatus.FULFILLED);
        }
        return requestService.toResponse(need, true);
    }

    @Transactional
    public RequestResponse noShow(Long requestId, Long pledgeId) {
        BloodRequest need = findMyNeed(requestId);
        Pledge p = findActivePledge(requestId, pledgeId);
        p.setStatus(PledgeStatus.NO_SHOW);
        pledgeRepository.save(p);

        publishPledgeEvent("PledgeNoShow", p);
        publishProgress(need);
        return requestService.toResponse(need, true);
    }

    @Transactional
    public RequestResponse cancelNeed(Long requestId) {
        BloodRequest need = findMyNeed(requestId);
        if (need.getStatus() != RequestStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "This need is already closed");
        }
        close(need, RequestStatus.CANCELLED);
        return requestService.toResponse(need, true);
    }

    /** Closing (FULFILLED or CANCELLED): always the same steps. */
    public void close(BloodRequest need, RequestStatus finalStatus) {
        need.setStatus(finalStatus);
        need.setClosedAt(Instant.now());
        requestRepository.save(need);

        // release the donors who promised but were not confirmed
        for (Pledge p : pledgeRepository.findByRequestIdAndStatus(need.getId(), PledgeStatus.PLEDGED)) {
            p.setStatus(PledgeStatus.CANCELLED);
            pledgeRepository.save(p);
        }

        long confirmed = count(need.getId(), PledgeStatus.CONFIRMED);
        Map<String, Object> event = new HashMap<>();
        event.put("requestId", need.getId());
        event.put("finalStatus", finalStatus.name());
        event.put("unitsConfirmed", confirmed);
        eventPublisher.publish(KafkaConfig.BLOOD_REQUESTS, need.getId(), "RequestClosed", event);

        Map<String, String> params = new HashMap<>();
        params.put("requestId", String.valueOf(need.getId()));
        params.put("finalStatus", finalStatus.name());
        params.put("unitsConfirmed", String.valueOf(confirmed));
        notificationSender.send("notify.hospital.closed", need.getHospitalId(), need.getHospitalEmail(),
                need.getHospitalName(), params);
        System.out.println("Need " + need.getId() + " closed: " + finalStatus);
    }

    // ------------------------------------------------------------------ helpers

    private BloodRequest findNeed(Long requestId) {
        return requestRepository.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Need " + requestId + " not found"));
    }

    /** The need must belong to the calling hospital. */
    private BloodRequest findMyNeed(Long requestId) {
        if (!CurrentUser.role().equals("HOSPITAL")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the hospital that owns this need can do this");
        }
        BloodRequest need = findNeed(requestId);
        if (!need.getHospitalId().equals(CurrentUser.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This need belongs to another hospital");
        }
        return need;
    }

    /** The pledge must exist on this need and still be PLEDGED. */
    private Pledge findActivePledge(Long requestId, Long pledgeId) {
        Pledge p = pledgeRepository.findById(pledgeId).orElse(null);
        if (p == null || !p.getRequestId().equals(requestId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Pledge " + pledgeId + " not found on need " + requestId);
        }
        if (p.getStatus() != PledgeStatus.PLEDGED) {
            throw new ApiException(HttpStatus.CONFLICT, "Pledge " + pledgeId + " is already " + p.getStatus());
        }
        return p;
    }

    private long count(Long requestId, PledgeStatus status) {
        return pledgeRepository.countByRequestIdAndStatus(requestId, status);
    }

    private void publishPledgeEvent(String eventType, Pledge p) {
        Map<String, Object> event = new HashMap<>();
        event.put("requestId", p.getRequestId());
        event.put("pledgeId", p.getId());
        event.put("donorId", p.getDonorId());
        event.put("donorFirstName", p.getDonorFirstName());
        event.put("bloodType", p.getDonorBloodType().name());
        eventPublisher.publish(KafkaConfig.DONOR_RESPONSES, p.getRequestId(), eventType, event);
    }

    private void publishProgress(BloodRequest need) {
        Map<String, Object> event = new HashMap<>();
        event.put("requestId", need.getId());
        event.put("unitsNeeded", need.getUnitsNeeded());
        event.put("unitsPledged", count(need.getId(), PledgeStatus.PLEDGED));
        event.put("unitsConfirmed", count(need.getId(), PledgeStatus.CONFIRMED));
        eventPublisher.publish(KafkaConfig.BLOOD_REQUESTS, need.getId(), "RequestProgressUpdated", event);
    }
}
