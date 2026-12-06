package tn.tp.dev.requestservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.tp.dev.requestservice.dto.CreateRequestDto;
import tn.tp.dev.requestservice.dto.PledgeResponse;
import tn.tp.dev.requestservice.dto.RequestResponse;
import tn.tp.dev.requestservice.exception.ForbiddenException;
import tn.tp.dev.requestservice.exception.NotFoundException;
import tn.tp.dev.requestservice.model.*;
import tn.tp.dev.requestservice.repository.BloodRequestRepository;
import tn.tp.dev.requestservice.repository.PledgeRepository;
import tn.tp.dev.requestservice.security.CurrentUser;
import lombok.extern.slf4j.Slf4j;
import tn.tp.dev.requestservice.client.DonorClient;
import tn.tp.dev.requestservice.client.EligibleDonor;
import tn.tp.dev.requestservice.repository.NotifiedDonorRepository;
import tn.tp.dev.requestservice.event.EventPublisher;
import tn.tp.dev.requestservice.event.RequestCreatedPayload;
import tn.tp.dev.requestservice.event.Topics;
import tn.tp.dev.requestservice.notification.NotificationSender;
import tn.tp.dev.requestservice.notification.Templates;
import java.util.Map;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BloodRequestService {

    private final BloodRequestRepository requestRepository;
    private final PledgeRepository pledgeRepository;
    private final NotifiedDonorRepository notifiedDonorRepository;   // new
    private final DonorClient donorClient;                           // new: Spring injects the fake
    private final EventPublisher eventPublisher;                     // step 8
    private final NotificationSender notificationSender;             // step 9

    /** POST /api/requests: only an ACTIVE hospital (same rule as the gateway, checked again here). */
    @Transactional
    public RequestResponse create(CreateRequestDto dto) {
        if (!"HOSPITAL".equals(CurrentUser.role()) || !"ACTIVE".equals(CurrentUser.status())) {
            throw new ForbiddenException("Only an approved hospital can publish a need");
        }

        BloodRequest r = new BloodRequest();
        // Who: from the token, never from the body
        r.setHospitalId(CurrentUser.id());
        r.setHospitalName(CurrentUser.name());
        r.setHospitalEmail(CurrentUser.email());
        // What: from the body
        r.setBloodType(dto.bloodType());
        r.setUnitsNeeded(dto.unitsNeeded());
        r.setUrgency(dto.urgency());
        r.setCity(dto.city());
        r.setLat(dto.lat());
        r.setLng(dto.lng());
        r.setDeadline(dto.deadline());
        // Starting state
        r.setStatus(RequestStatus.OPEN);
        r.setEscalationWave(1);
        r.setCurrentRadiusKm(dto.urgency().getInitialRadiusKm()); // section 4.3
        r.setCreatedAt(Instant.now());

        BloodRequest saved = requestRepository.save(r);

        // Step 7: find the matching donors and remember who was alerted (wave 1)
        List<EligibleDonor> donors = donorClient.findEligible(
                saved.getBloodType().name(), saved.getLat(), saved.getLng(),
                saved.getCurrentRadiusKm(), saved.getUrgency().name(), List.of());
        for (EligibleDonor d : donors) {
            notifiedDonorRepository.save(new NotifiedDonor(saved.getId(), d.donorId(), 1));
        }
        log.info("Need {} ({} {}): notified donors {}", saved.getId(), saved.getBloodType(), saved.getUrgency(),
                donors.stream().map(EligibleDonor::donorId).toList());

        // Step 8: tell the other services (alert-service) that a need was created
        List<Long> notifiedIds = donors.stream().map(EligibleDonor::donorId).toList();
        eventPublisher.publish(Topics.BLOOD_REQUESTS, saved.getId(), "RequestCreated",
                new RequestCreatedPayload(saved.getId(), saved.getHospitalId(), saved.getHospitalName(),
                        saved.getBloodType().name(), saved.getUnitsNeeded(), saved.getUrgency().name(),
                        saved.getCity(), saved.getLat(), saved.getLng(), saved.getDeadline(), notifiedIds));

        // Step 9: ask notification-service to alert each matched donor (one message per donor)
        for (EligibleDonor d : donors) {
            notificationSender.send(Templates.DONOR_URGENT, d.donorId(), d.email(), d.firstName(), Map.of(
                    "bloodType", saved.getBloodType().name(),
                    "hospitalName", saved.getHospitalName(),
                    "city", saved.getCity(),
                    "distanceKm", String.valueOf(d.distanceKm()),
                    "urgency", saved.getUrgency().name(),
                    "deadline", saved.getDeadline().toString(),
                    "requestId", String.valueOf(saved.getId())));
        }
        return toResponse(saved, false);
    }

    /** GET /api/requests: a hospital sees its own needs, a donor the OPEN ones, an admin all. */
    @Transactional(readOnly = true)
    public List<RequestResponse> list(RequestStatus status, BloodType bloodType) {
        List<BloodRequest> base = switch (CurrentUser.role()) {
            case "HOSPITAL" -> requestRepository.findByHospitalId(CurrentUser.id());
            case "DONOR" -> requestRepository.findByStatus(RequestStatus.OPEN);
            default -> requestRepository.findAll(); // ADMIN
        };
        return base.stream()
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> bloodType == null || r.getBloodType() == bloodType)
                .map(r -> toResponse(r, false))
                .toList();
    }

    /** GET /api/requests/{id}: 404 if missing, 403 if a hospital asks for another hospital's need. */
    @Transactional(readOnly = true)
    public RequestResponse get(Long id) {
        BloodRequest r = requestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Need " + id + " not found"));
        if ("HOSPITAL".equals(CurrentUser.role()) && !r.getHospitalId().equals(CurrentUser.id())) {
            throw new ForbiddenException("This need belongs to another hospital");
        }
        return toResponse(r, true);
    }

    /** Entity -> API object, with the counts (and the pledges if withPledges). */
    private RequestResponse toResponse(BloodRequest r, boolean withPledges) {
        long pledged = pledgeRepository.countByRequestIdAndStatus(r.getId(), PledgeStatus.PLEDGED);
        long confirmed = pledgeRepository.countByRequestIdAndStatus(r.getId(), PledgeStatus.CONFIRMED);
        List<PledgeResponse> pledges = withPledges
                ? pledgeRepository.findByRequestId(r.getId()).stream().map(PledgeResponse::from).toList()
                : null;
        return RequestResponse.from(r, pledged, confirmed, pledges);
    }
}