package tn.tp.dev.requestservice.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.tp.dev.requestservice.client.DonorClient;
import tn.tp.dev.requestservice.dto.CreateRequestDto;
import tn.tp.dev.requestservice.dto.EligibleDonor;
import tn.tp.dev.requestservice.dto.PledgeResponse;
import tn.tp.dev.requestservice.dto.RequestResponse;
import tn.tp.dev.requestservice.exception.ApiException;
import tn.tp.dev.requestservice.messaging.EventPublisher;
import tn.tp.dev.requestservice.messaging.KafkaConfig;
import tn.tp.dev.requestservice.messaging.NotificationSender;
import tn.tp.dev.requestservice.model.*;
import tn.tp.dev.requestservice.repository.BloodRequestRepository;
import tn.tp.dev.requestservice.repository.NotifiedDonorRepository;
import tn.tp.dev.requestservice.repository.PledgeRepository;
import tn.tp.dev.requestservice.security.CurrentUser;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Create, list and read needs (steps 6 to 9). */
@Service
public class RequestService {

    @Autowired
    private BloodRequestRepository requestRepository;

    @Autowired
    private PledgeRepository pledgeRepository;

    @Autowired
    private NotifiedDonorRepository notifiedDonorRepository;

    @Autowired
    private DonorClient donorClient;

    @Autowired
    private EventPublisher eventPublisher;

    @Autowired
    private NotificationSender notificationSender;

    @Transactional
    public RequestResponse create(CreateRequestDto dto, String token) {
        if (!CurrentUser.role().equals("HOSPITAL") || !CurrentUser.status().equals("ACTIVE")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only an approved hospital can publish a need");
        }

        // 1. save the need (the hospital comes from the token)
        BloodRequest r = new BloodRequest();
        r.setHospitalId(CurrentUser.id());
        r.setHospitalName(CurrentUser.name());
        r.setHospitalEmail(CurrentUser.email());
        r.setBloodType(dto.bloodType());
        r.setUnitsNeeded(dto.unitsNeeded());
        r.setUrgency(dto.urgency());
        r.setCity(dto.city());
        r.setLat(dto.lat());
        r.setLng(dto.lng());
        r.setDeadline(dto.deadline());
        r.setStatus(RequestStatus.OPEN);
        r.setEscalationWave(1);
        r.setCurrentRadiusKm(dto.urgency().initialRadiusKm());
        r.setCreatedAt(Instant.now());
        r = requestRepository.save(r);

        // 2. find the matching donors (step 7) and remember them
        List<EligibleDonor> donors = donorClient.findEligible(r.getBloodType().name(), r.getLat(), r.getLng(),
                r.getCurrentRadiusKm(), r.getUrgency().name(), token);
        List<Long> donorIds = new ArrayList<>();
        for (EligibleDonor d : donors) {
            notifiedDonorRepository.save(new NotifiedDonor(null, r.getId(), d.donorId(), 1));
            donorIds.add(d.donorId());
        }
        System.out.println("Need " + r.getId() + " (" + r.getBloodType() + " " + r.getUrgency() + "): notified donors " + donorIds);

        // 3. Kafka event RequestCreated (step 8)
        Map<String, Object> event = new HashMap<>();
        event.put("requestId", r.getId());
        event.put("hospitalId", r.getHospitalId());
        event.put("hospitalName", r.getHospitalName());
        event.put("bloodType", r.getBloodType().name());
        event.put("unitsNeeded", r.getUnitsNeeded());
        event.put("urgency", r.getUrgency().name());
        event.put("city", r.getCity());
        event.put("lat", r.getLat());
        event.put("lng", r.getLng());
        event.put("deadline", r.getDeadline());
        event.put("notifiedDonorIds", donorIds);
        eventPublisher.publish(KafkaConfig.BLOOD_REQUESTS, r.getId(), "RequestCreated", event);

        // 4. one urgent email per donor through RabbitMQ (step 9)
        for (EligibleDonor d : donors) {
            Map<String, String> params = new HashMap<>();
            params.put("bloodType", r.getBloodType().name());
            params.put("hospitalName", r.getHospitalName());
            params.put("city", r.getCity());
            params.put("distanceKm", String.valueOf(d.distanceKm()));
            params.put("urgency", r.getUrgency().name());
            params.put("deadline", r.getDeadline().toString());
            params.put("requestId", String.valueOf(r.getId()));
            notificationSender.send("notify.donor.urgent", d.donorId(), d.email(), d.firstName(), params);
        }

        return toResponse(r, false);
    }

    /** A hospital sees its own needs, a donor the OPEN ones, an admin all. */
    public List<RequestResponse> list(RequestStatus status, BloodType bloodType) {
        List<BloodRequest> needs;
        if (CurrentUser.role().equals("HOSPITAL")) {
            needs = requestRepository.findByHospitalId(CurrentUser.id());
        } else if (CurrentUser.role().equals("DONOR")) {
            needs = requestRepository.findByStatus(RequestStatus.OPEN);
        } else {
            needs = requestRepository.findAll();
        }

        List<RequestResponse> result = new ArrayList<>();
        for (BloodRequest r : needs) {
            if (status != null && r.getStatus() != status) continue;
            if (bloodType != null && r.getBloodType() != bloodType) continue;
            result.add(toResponse(r, false));
        }
        return result;
    }

    public RequestResponse get(Long id) {
        BloodRequest r = requestRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Need " + id + " not found"));
        if (CurrentUser.role().equals("HOSPITAL") && !r.getHospitalId().equals(CurrentUser.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This need belongs to another hospital");
        }
        return toResponse(r, true);
    }

    /** Entity -> API answer, with the counts (and the pledges in the detail). */
    public RequestResponse toResponse(BloodRequest r, boolean withPledges) {
        long pledged = pledgeRepository.countByRequestIdAndStatus(r.getId(), PledgeStatus.PLEDGED);
        long confirmed = pledgeRepository.countByRequestIdAndStatus(r.getId(), PledgeStatus.CONFIRMED);
        List<PledgeResponse> pledges = null;
        if (withPledges) {
            pledges = new ArrayList<>();
            for (Pledge p : pledgeRepository.findByRequestId(r.getId())) {
                pledges.add(PledgeResponse.from(p));
            }
        }
        return new RequestResponse(r.getId(), r.getHospitalId(), r.getHospitalName(), r.getBloodType(),
                r.getUnitsNeeded(), r.getUrgency(), r.getCity(), r.getLat(), r.getLng(), r.getDeadline(),
                r.getStatus(), r.getCurrentRadiusKm(), r.getEscalationWave(), r.getCreatedAt(), r.getClosedAt(),
                pledged, confirmed, pledges);
    }
}
