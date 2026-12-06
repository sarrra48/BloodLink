package tn.tp.dev.requestservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.tp.dev.requestservice.client.DonorClient;
import tn.tp.dev.requestservice.client.DonorEligibility;
import tn.tp.dev.requestservice.dto.PledgeResponse;
import tn.tp.dev.requestservice.dto.RequestResponse;
import tn.tp.dev.requestservice.event.*;
import tn.tp.dev.requestservice.exception.ConflictException;
import tn.tp.dev.requestservice.exception.ForbiddenException;
import tn.tp.dev.requestservice.exception.NotFoundException;
import tn.tp.dev.requestservice.model.*;
import tn.tp.dev.requestservice.notification.NotificationSender;
import tn.tp.dev.requestservice.notification.Templates;
import tn.tp.dev.requestservice.repository.BloodRequestRepository;
import tn.tp.dev.requestservice.repository.PledgeRepository;
import tn.tp.dev.requestservice.security.CurrentUser;

import java.time.Instant;
import java.util.Map;

/**
 * Step 10: everything that changes a need after its creation
 * (pledge, cancel pledge, confirm, no-show, cancel need, closing).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RequestLifecycleService {

    private final BloodRequestRepository requestRepository;
    private final PledgeRepository pledgeRepository;
    private final DonorClient donorClient;
    private final EventPublisher eventPublisher;
    private final NotificationSender notificationSender;
    private final BloodRequestService bloodRequestService;

    // ------------------------------------------------------------------ donor actions

    /** POST /api/requests/{id}/pledges - a donor promises to come. */
    @Transactional
    public PledgeResponse pledge(Long requestId) {
        requireRole("DONOR", "Only a donor can pledge");
        BloodRequest need = findNeed(requestId);
        Long donorId = CurrentUser.id();

        // 1. the need must still accept pledges
        if (need.getStatus() != RequestStatus.OPEN || need.getDeadline().isBefore(Instant.now())) {
            throw new ConflictException("This need is closed");
        }
        // 2. one active pledge per donor, in the whole system (section 4.2)
        if (pledgeRepository.existsByDonorIdAndStatus(donorId, PledgeStatus.PLEDGED)) {
            throw new ConflictException("ACTIVE_PLEDGE: you already have an active pledge");
        }
        // 3. eligible right now? (donor-service decides: age, weight, cooldown, availability)
        DonorEligibility e = donorClient.checkEligibility(donorId);
        if (!e.eligible()) {
            throw new ConflictException("Not eligible: " + String.join(", ", e.reasons()));
        }
        // 4. compatible blood type? (table 4.1)
        BloodType donorType = BloodType.valueOf(e.bloodType());
        if (!need.getBloodType().canReceiveFrom(donorType)) {
            throw new ConflictException("Blood type " + donorType + " cannot give to " + need.getBloodType());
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
        notificationSender.send(Templates.HOSPITAL_PLEDGE, need.getHospitalId(), need.getHospitalEmail(),
                need.getHospitalName(), Map.of(
                        "donorFirstName", p.getDonorFirstName(),
                        "bloodType", p.getDonorBloodType().name(),
                        "requestId", String.valueOf(requestId),
                        "unitsPledged", String.valueOf(count(requestId, PledgeStatus.PLEDGED)),
                        "unitsNeeded", String.valueOf(need.getUnitsNeeded())));
        return PledgeResponse.from(p);
    }

    /** DELETE /api/requests/{id}/pledges/me - a donor cancels their own pledge. */
    @Transactional
    public void cancelMyPledge(Long requestId) {
        requireRole("DONOR", "Only a donor can cancel a pledge");
        BloodRequest need = findNeed(requestId);
        Pledge p = pledgeRepository.findByRequestIdAndDonorIdAndStatus(requestId, CurrentUser.id(), PledgeStatus.PLEDGED)
                .orElseThrow(() -> new NotFoundException("You have no active pledge on need " + requestId));
        p.setStatus(PledgeStatus.CANCELLED);
        publishPledgeEvent("PledgeCancelled", p);
        publishProgress(need);
    }

    // ------------------------------------------------------------------ hospital actions

    /** PATCH /api/requests/{id}/pledges/{pledgeId}/confirm - the donor came and gave blood. */
    @Transactional
    public RequestResponse confirm(Long requestId, Long pledgeId) {
        BloodRequest need = findOwnedNeed(requestId);
        Pledge p = findActivePledge(requestId, pledgeId);
        p.setStatus(PledgeStatus.CONFIRMED);
        Instant now = Instant.now();

        // B's donor-service listens to this and updates the donor's last donation date
        eventPublisher.publish(Topics.DONATIONS, p.getDonorId(), "DonationConfirmed",
                new DonationConfirmedPayload(p.getId(), p.getDonorId(), requestId, need.getHospitalId(),
                        need.getHospitalName(), p.getDonorBloodType().name(), now));
        publishProgress(need);
        notificationSender.send(Templates.DONOR_THANKS, p.getDonorId(), p.getDonorEmail(), p.getDonorFirstName(),
                Map.of("hospitalName", need.getHospitalName(), "donatedAt", now.toString()));

        // enough confirmed donations -> the need is FULFILLED
        if (count(requestId, PledgeStatus.CONFIRMED) >= need.getUnitsNeeded()) {
            close(need, RequestStatus.FULFILLED);
        }
        return bloodRequestService.get(requestId);
    }

    /** PATCH /api/requests/{id}/pledges/{pledgeId}/no-show - the donor did not come. */
    @Transactional
    public RequestResponse noShow(Long requestId, Long pledgeId) {
        BloodRequest need = findOwnedNeed(requestId);
        Pledge p = findActivePledge(requestId, pledgeId);
        p.setStatus(PledgeStatus.NO_SHOW);
        publishPledgeEvent("PledgeNoShow", p);
        publishProgress(need);
        return bloodRequestService.get(requestId);
    }

    /** PATCH /api/requests/{id}/cancel - the hospital cancels its need. */
    @Transactional
    public RequestResponse cancelNeed(Long requestId) {
        BloodRequest need = findOwnedNeed(requestId);
        if (need.getStatus() != RequestStatus.OPEN) {
            throw new ConflictException("This need is already closed");
        }
        close(need, RequestStatus.CANCELLED);
        return bloodRequestService.get(requestId);
    }

    // ------------------------------------------------------------------ closing (one place)

    /** FULFILLED / CANCELLED (and EXPIRED in the bonus job): same steps every time. */
    public void close(BloodRequest need, RequestStatus finalStatus) {
        need.setStatus(finalStatus);
        need.setClosedAt(Instant.now());
        requestRepository.save(need);

        // release the donors who promised but were not confirmed
        for (Pledge p : pledgeRepository.findByRequestIdAndStatus(need.getId(), PledgeStatus.PLEDGED)) {
            p.setStatus(PledgeStatus.CANCELLED);
        }

        long confirmed = count(need.getId(), PledgeStatus.CONFIRMED);
        eventPublisher.publish(Topics.BLOOD_REQUESTS, need.getId(), "RequestClosed",
                new RequestClosedPayload(need.getId(), finalStatus.name(), confirmed));
        notificationSender.send(Templates.HOSPITAL_CLOSED, need.getHospitalId(), need.getHospitalEmail(),
                need.getHospitalName(), Map.of(
                        "requestId", String.valueOf(need.getId()),
                        "finalStatus", finalStatus.name(),
                        "unitsConfirmed", String.valueOf(confirmed)));
        log.info("Need {} closed: {} ({} confirmed)", need.getId(), finalStatus, confirmed);
    }

    // ------------------------------------------------------------------ helpers

    private void requireRole(String role, String message) {
        if (!role.equals(CurrentUser.role())) throw new ForbiddenException(message);
    }

    private BloodRequest findNeed(Long requestId) {
        return requestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Need " + requestId + " not found"));
    }

    /** The need must exist and belong to the calling hospital. */
    private BloodRequest findOwnedNeed(Long requestId) {
        requireRole("HOSPITAL", "Only the hospital that owns this need can do this");
        BloodRequest need = findNeed(requestId);
        if (!need.getHospitalId().equals(CurrentUser.id())) {
            throw new ForbiddenException("This need belongs to another hospital");
        }
        return need;
    }

    /** The pledge must exist, belong to this need, and still be PLEDGED. */
    private Pledge findActivePledge(Long requestId, Long pledgeId) {
        Pledge p = pledgeRepository.findById(pledgeId)
                .filter(x -> x.getRequestId().equals(requestId))
                .orElseThrow(() -> new NotFoundException("Pledge " + pledgeId + " not found on need " + requestId));
        if (p.getStatus() != PledgeStatus.PLEDGED) {
            throw new ConflictException("Pledge " + pledgeId + " is already " + p.getStatus());
        }
        return p;
    }

    private long count(Long requestId, PledgeStatus status) {
        return pledgeRepository.countByRequestIdAndStatus(requestId, status);
    }

    private void publishPledgeEvent(String eventType, Pledge p) {
        eventPublisher.publish(Topics.DONOR_RESPONSES, p.getRequestId(), eventType,
                new PledgePayload(p.getRequestId(), p.getId(), p.getDonorId(), p.getDonorFirstName(),
                        p.getDonorBloodType().name()));
    }

    private void publishProgress(BloodRequest need) {
        eventPublisher.publish(Topics.BLOOD_REQUESTS, need.getId(), "RequestProgressUpdated",
                new ProgressPayload(need.getId(), need.getUnitsNeeded(),
                        count(need.getId(), PledgeStatus.PLEDGED), count(need.getId(), PledgeStatus.CONFIRMED)));
    }
}