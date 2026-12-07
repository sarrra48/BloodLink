package tn.tp.dev.requestservice;

import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.tp.dev.requestservice.dto.CreateRequestDto;
import tn.tp.dev.requestservice.dto.RequestResponse;
import tn.tp.dev.requestservice.exception.ApiException;
import tn.tp.dev.requestservice.messaging.EventPublisher;
import tn.tp.dev.requestservice.messaging.NotificationSender;
import tn.tp.dev.requestservice.model.BloodType;
import tn.tp.dev.requestservice.model.PledgeStatus;
import tn.tp.dev.requestservice.model.RequestStatus;
import tn.tp.dev.requestservice.model.Urgency;
import tn.tp.dev.requestservice.service.PledgeService;
import tn.tp.dev.requestservice.service.RequestService;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The pledge rules of step 10, on the real services + H2 + the fake donor client.
 * Kafka and RabbitMQ are replaced by mocks, so no Docker is needed.
 */
@SpringBootTest(properties = {"eureka.client.enabled=false", "donor.client=fake", "spring.kafka.admin.auto-create=false"})
class PledgeRulesTest {

    @Autowired private RequestService requestService;
    @Autowired private PledgeService pledgeService;
    @MockitoBean private EventPublisher eventPublisher;
    @MockitoBean private NotificationSender notificationSender;

    /** Pretends a user is logged in, like JwtAuthFilter does. */
    private static void loginAs(long id, String role, String name) {
        var claims = Jwts.claims().subject(String.valueOf(id)).add("role", role).add("status", "ACTIVE")
                .add("name", name).add("email", name.toLowerCase() + "@bloodlink.tn").build();
        var auth = new UsernamePasswordAuthenticationToken(String.valueOf(id), null, List.of());
        auth.setDetails(claims);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private Long newNeed(BloodType type, int units) {
        loginAs(2, "HOSPITAL", "CHU Tunis");
        RequestResponse r = requestService.create(new CreateRequestDto(type, units, Urgency.CRITICAL, "Tunis",
                36.8065, 10.1815, Instant.now().plusSeconds(3600)), "Bearer test");
        return r.id();
    }

    private static int status(Runnable action) {
        return assertThrows(ApiException.class, action::run).getStatus().value();
    }

    @Test
    void fullFlow_pledgeConfirmFulfilled() {
        Long need = newNeed(BloodType.A_NEG, 2);

        loginAs(4, "DONOR", "Sami");
        Long samiPledge = pledgeService.pledge(need, "Bearer test").id();
        assertEquals(409, status(() -> pledgeService.pledge(need, "Bearer test")));   // second active pledge

        loginAs(5, "DONOR", "Ines");
        Long inesPledge = pledgeService.pledge(need, "Bearer test").id();             // O_NEG -> A_NEG ok

        loginAs(2, "HOSPITAL", "CHU Tunis");
        assertEquals(RequestStatus.OPEN, pledgeService.confirm(need, samiPledge).status());
        assertEquals(409, status(() -> pledgeService.confirm(need, samiPledge)));       // already confirmed
        RequestResponse done = pledgeService.confirm(need, inesPledge);
        assertEquals(RequestStatus.FULFILLED, done.status());
        assertEquals(2, done.unitsConfirmed());

        loginAs(5, "DONOR", "Ines");
        assertEquals(409, status(() -> pledgeService.pledge(need, "Bearer test")));   // need closed
    }

    @Test
    void karimInCooldownCannotPledge() {
        Long need = newNeed(BloodType.A_NEG, 1);
        loginAs(6, "DONOR", "Karim");
        ApiException e = assertThrows(ApiException.class, () -> pledgeService.pledge(need, "Bearer test"));
        assertEquals("Not eligible: COOLDOWN", e.getMessage());
    }

    @Test
    void incompatibleBloodTypeIsRefused() {
        Long need = newNeed(BloodType.O_NEG, 1);
        loginAs(4, "DONOR", "Sami");
        ApiException e = assertThrows(ApiException.class, () -> pledgeService.pledge(need, "Bearer test"));
        assertEquals("Blood type A_NEG cannot give to O_NEG", e.getMessage());
    }

    @Test
    void onlyTheOwnerHospitalCanConfirmAndCancel() {
        Long need = newNeed(BloodType.A_NEG, 3);
        loginAs(3, "HOSPITAL", "Clinique Sfax");
        assertEquals(403, status(() -> pledgeService.cancelNeed(need)));
        loginAs(4, "DONOR", "Sami");
        assertEquals(403, status(() -> pledgeService.cancelNeed(need)));
    }

    @Test
    void cancellingANeedReleasesThePledges() {
        Long need = newNeed(BloodType.A_NEG, 3);
        loginAs(4, "DONOR", "Sami");
        pledgeService.pledge(need, "Bearer test");
        loginAs(2, "HOSPITAL", "CHU Tunis");
        RequestResponse r = pledgeService.cancelNeed(need);
        assertEquals(RequestStatus.CANCELLED, r.status());
        assertEquals(PledgeStatus.CANCELLED, r.pledges().get(0).status());
    }
}
