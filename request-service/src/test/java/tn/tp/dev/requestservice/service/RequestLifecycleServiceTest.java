package tn.tp.dev.requestservice.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tn.tp.dev.requestservice.client.DonorClient;
import tn.tp.dev.requestservice.client.DonorEligibility;
import tn.tp.dev.requestservice.event.EventPublisher;
import tn.tp.dev.requestservice.event.Topics;
import tn.tp.dev.requestservice.exception.ConflictException;
import tn.tp.dev.requestservice.exception.ForbiddenException;
import tn.tp.dev.requestservice.model.*;
import tn.tp.dev.requestservice.notification.NotificationSender;
import tn.tp.dev.requestservice.repository.BloodRequestRepository;
import tn.tp.dev.requestservice.repository.PledgeRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Step 15: unit tests of the pledge rules (step 10), with Mockito.
 * No database, no Kafka, no RabbitMQ: every dependency is a mock, so only the rules are tested.
 */
class RequestLifecycleServiceTest {

    private final BloodRequestRepository requestRepository = mock(BloodRequestRepository.class);
    private final PledgeRepository pledgeRepository = mock(PledgeRepository.class);
    private final DonorClient donorClient = mock(DonorClient.class);
    private final EventPublisher eventPublisher = mock(EventPublisher.class);
    private final NotificationSender notificationSender = mock(NotificationSender.class);
    private final BloodRequestService bloodRequestService = mock(BloodRequestService.class);

    private final RequestLifecycleService service = new RequestLifecycleService(
            requestRepository, pledgeRepository, donorClient, eventPublisher, notificationSender, bloodRequestService);

    private BloodRequest need;

    // ------------------------------------------------------------------ setup

    /** Pretends a user is logged in, like JwtAuthFilter does (CurrentUser reads these claims). */
    private static void loginAs(long id, String role, String name, String email) {
        Claims claims = Jwts.claims().subject(String.valueOf(id))
                .add("role", role).add("status", "ACTIVE").add("name", name).add("email", email).build();
        var auth = new UsernamePasswordAuthenticationToken(String.valueOf(id), null, List.of());
        auth.setDetails(claims);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @BeforeEach
    void setUp() {
        need = new BloodRequest();
        need.setId(1L);
        need.setHospitalId(2L);
        need.setHospitalName("CHU Tunis");
        need.setHospitalEmail("chu.tunis@bloodlink.tn");
        need.setBloodType(BloodType.A_NEG);
        need.setUnitsNeeded(1);
        need.setUrgency(Urgency.CRITICAL);
        need.setStatus(RequestStatus.OPEN);
        need.setDeadline(Instant.now().plusSeconds(3600));
        when(requestRepository.findById(1L)).thenReturn(Optional.of(need));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static DonorEligibility eligible(long id, String name, String type) {
        return new DonorEligibility(id, name, name.toLowerCase() + "@x.tn", type, true, List.of(), null);
    }

    // ------------------------------------------------------------------ pledge rules

    @Test
    void pledgeOnClosedNeedIsRefused() {
        need.setStatus(RequestStatus.FULFILLED);
        loginAs(4, "DONOR", "Sami", "donor1@bloodlink.tn");

        ConflictException e = assertThrows(ConflictException.class, () -> service.pledge(1L));
        assertEquals("This need is closed", e.getMessage());
        verify(pledgeRepository, never()).save(any());
    }

    @Test
    void secondActivePledgeIsRefused() {
        loginAs(4, "DONOR", "Sami", "donor1@bloodlink.tn");
        when(pledgeRepository.existsByDonorIdAndStatus(4L, PledgeStatus.PLEDGED)).thenReturn(true);

        ConflictException e = assertThrows(ConflictException.class, () -> service.pledge(1L));
        assertTrue(e.getMessage().startsWith("ACTIVE_PLEDGE"));
        verify(pledgeRepository, never()).save(any());
    }

    @Test
    void ineligibleDonorIsRefused() {
        loginAs(6, "DONOR", "Karim", "donor3@bloodlink.tn");
        when(donorClient.checkEligibility(6L)).thenReturn(new DonorEligibility(6L, "Karim", "donor3@bloodlink.tn",
                "A_NEG", false, List.of("COOLDOWN"), LocalDate.of(2027, 3, 1)));

        ConflictException e = assertThrows(ConflictException.class, () -> service.pledge(1L));
        assertEquals("Not eligible: COOLDOWN", e.getMessage());
    }

    @Test
    void incompatibleBloodTypeIsRefused() {
        need.setBloodType(BloodType.O_NEG);                       // O_NEG patient: only O_NEG donors
        loginAs(4, "DONOR", "Sami", "donor1@bloodlink.tn");
        when(donorClient.checkEligibility(4L)).thenReturn(eligible(4, "Sami", "A_NEG"));

        ConflictException e = assertThrows(ConflictException.class, () -> service.pledge(1L));
        assertEquals("Blood type A_NEG cannot give to O_NEG", e.getMessage());
    }

    @Test
    void hospitalCannotPledge() {
        loginAs(2, "HOSPITAL", "CHU Tunis", "chu.tunis@bloodlink.tn");
        assertThrows(ForbiddenException.class, () -> service.pledge(1L));
    }

    @Test
    void validPledgeIsSavedAndAnnounced() {
        loginAs(5, "DONOR", "Ines", "donor2@bloodlink.tn");
        when(donorClient.checkEligibility(5L)).thenReturn(eligible(5, "Ines", "O_NEG"));   // O_NEG -> A_NEG ok
        when(pledgeRepository.save(any())).thenAnswer(inv -> { Pledge p = inv.getArgument(0); p.setId(10L); return p; });

        var response = service.pledge(1L);

        assertEquals(PledgeStatus.PLEDGED, response.status());
        assertEquals("Ines", response.donorFirstName());
        verify(eventPublisher).publish(eq(Topics.DONOR_RESPONSES), eq(1L), eq("DonorPledged"), any());
    }

    // ------------------------------------------------------------------ confirm / closing

    @Test
    void confirmingTheLastUnitFulfillsTheNeedAndReleasesTheOthers() {
        loginAs(2, "HOSPITAL", "CHU Tunis", "chu.tunis@bloodlink.tn");
        Pledge sami = pledge(10L, 4L, "Sami");
        Pledge ines = pledge(11L, 5L, "Ines");                    // still PLEDGED when the need closes
        when(pledgeRepository.findById(10L)).thenReturn(Optional.of(sami));
        when(pledgeRepository.countByRequestIdAndStatus(1L, PledgeStatus.CONFIRMED)).thenReturn(1L); // 1 of 1
        when(pledgeRepository.findByRequestIdAndStatus(1L, PledgeStatus.PLEDGED)).thenReturn(List.of(ines));

        service.confirm(1L, 10L);

        assertEquals(PledgeStatus.CONFIRMED, sami.getStatus());
        assertEquals(RequestStatus.FULFILLED, need.getStatus());
        assertNotNull(need.getClosedAt());
        assertEquals(PledgeStatus.CANCELLED, ines.getStatus());   // released
        verify(eventPublisher).publish(eq(Topics.DONATIONS), eq(4L), eq("DonationConfirmed"), any());
        verify(eventPublisher).publish(eq(Topics.BLOOD_REQUESTS), eq(1L), eq("RequestClosed"), any());
    }

    @Test
    void needStaysOpenWhileNotEnoughConfirmed() {
        need.setUnitsNeeded(2);
        loginAs(2, "HOSPITAL", "CHU Tunis", "chu.tunis@bloodlink.tn");
        when(pledgeRepository.findById(10L)).thenReturn(Optional.of(pledge(10L, 4L, "Sami")));
        when(pledgeRepository.countByRequestIdAndStatus(1L, PledgeStatus.CONFIRMED)).thenReturn(1L); // 1 of 2

        service.confirm(1L, 10L);

        assertEquals(RequestStatus.OPEN, need.getStatus());
        verify(eventPublisher, never()).publish(any(), any(), eq("RequestClosed"), any());
    }

    @Test
    void anotherHospitalCannotConfirm() {
        loginAs(3, "HOSPITAL", "Clinique Sfax", "clinique.sfax@bloodlink.tn");
        ForbiddenException e = assertThrows(ForbiddenException.class, () -> service.confirm(1L, 10L));
        assertEquals("This need belongs to another hospital", e.getMessage());
    }

    @Test
    void confirmingTwiceIsRefused() {
        loginAs(2, "HOSPITAL", "CHU Tunis", "chu.tunis@bloodlink.tn");
        Pledge sami = pledge(10L, 4L, "Sami");
        sami.setStatus(PledgeStatus.CONFIRMED);
        when(pledgeRepository.findById(10L)).thenReturn(Optional.of(sami));

        assertThrows(ConflictException.class, () -> service.confirm(1L, 10L));
    }

    private static Pledge pledge(long id, long donorId, String name) {
        Pledge p = new Pledge();
        p.setId(id);
        p.setRequestId(1L);
        p.setDonorId(donorId);
        p.setDonorFirstName(name);
        p.setDonorEmail(name.toLowerCase() + "@x.tn");
        p.setDonorBloodType(BloodType.A_NEG);
        p.setStatus(PledgeStatus.PLEDGED);
        return p;
    }
}
