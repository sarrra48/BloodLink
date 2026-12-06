package tn.tp.dev.alertservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.test.StepVerifier;
import tn.tp.dev.alertservice.security.AuthAttributes;
import tn.tp.dev.alertservice.stream.AlertEvent;
import tn.tp.dev.alertservice.stream.AlertHub;
import tn.tp.dev.alertservice.stream.StreamMessage;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Step 15 test of your PDF: the donor stream only lets that donor's events through (StepVerifier, like TP7). */
class AlertStreamControllerTest {

    private final AlertHub hub = new AlertHub();
    private final AlertStreamController controller = new AlertStreamController(hub);

    private static AlertEvent created(long id, List<Integer> notified) {
        return new AlertEvent("c" + id, "RequestCreated", id, Map.of(
                "requestId", id, "hospitalId", 2, "hospitalName", "CHU Tunis", "bloodType", "A_NEG",
                "urgency", "CRITICAL", "city", "Tunis", "unitsNeeded", 1, "notifiedDonorIds", notified));
    }

    private static MockServerWebExchange donor(long id) {
        MockServerWebExchange ex = MockServerWebExchange.from(MockServerHttpRequest.get("/api/alerts/stream/donor").build());
        ex.getAttributes().put(AuthAttributes.USER_ID, id);
        ex.getAttributes().put(AuthAttributes.ROLE, "DONOR");
        return ex;
    }

    @Test
    void donorOnlyReceivesNeedsHeWasAlertedAbout() {
        StepVerifier.create(controller.donorStream(donor(4)).filter(e -> e.data() != null).take(1))
                .then(() -> {
                    hub.accept(created(1, List.of(5)));      // Ines only -> not for Sami
                    hub.accept(created(2, List.of(4, 5)));   // Sami alerted -> for Sami
                })
                .assertNext(e -> {
                    assertEquals("alert", e.event());
                    assertEquals(2L, ((StreamMessage) e.data()).need().requestId());
                })
                .thenCancel()
                .verify();
    }

    @Test
    void donorOnlyReceivesHisOwnPledges() {
        hub.accept(created(1, List.of(4, 5)));
        StepVerifier.create(controller.donorStream(donor(4)).filter(e -> e.data() != null).skip(1).take(1)) // skip current state
                .then(() -> {
                    hub.accept(new AlertEvent("p1", "DonorPledged", 1L, Map.of("requestId", 1, "donorId", 5, "donorFirstName", "Ines")));
                    hub.accept(new AlertEvent("p2", "DonorPledged", 1L, Map.of("requestId", 1, "donorId", 4, "donorFirstName", "Sami")));
                })
                .assertNext(e -> {
                    assertEquals("progress", e.event());
                    assertEquals("Sami", ((StreamMessage) e.data()).donorFirstName());
                })
                .thenCancel()
                .verify();
    }

    @Test
    void publicBoardIsAnonymous() {
        StepVerifier.create(controller.publicStream().filter(e -> e.data() != null).take(1))
                .then(() -> hub.accept(created(1, List.of(4))))
                .assertNext(e -> assertNull(((StreamMessage) e.data()).need().hospitalName()))
                .thenCancel()
                .verify();
    }
}