package tn.tp.dev.alertservice;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.test.StepVerifier;
import tn.tp.dev.alertservice.controller.AlertController;
import tn.tp.dev.alertservice.stream.AlertHub;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Like TP7's reactor-test: the donor stream only lets that donor's events through. */
class AlertStreamTest {

    private final AlertHub hub = new AlertHub();
    private final AlertController controller = new AlertController();

    AlertStreamTest() {
        ReflectionTestUtils.setField(controller, "hub", hub);   // what @Autowired does in the real app
    }

    private static Map<String, Object> created(long id, List<Integer> notified) {
        return Map.of("eventType", "RequestCreated", "payload", Map.of(
                "requestId", id, "hospitalId", 2, "hospitalName", "CHU Tunis", "bloodType", "A_NEG",
                "urgency", "CRITICAL", "city", "Tunis", "unitsNeeded", 1, "notifiedDonorIds", notified));
    }

    private static MockServerWebExchange donor(long id) {
        MockServerWebExchange ex = MockServerWebExchange.from(MockServerHttpRequest.get("/api/alerts/stream/donor").build());
        ex.getAttributes().put("userId", id);
        ex.getAttributes().put("role", "DONOR");
        return ex;
    }

    @Test
    void memoryIsUpdated() {
        hub.accept(created(1, List.of(4, 5)));
        assertEquals("OPEN", hub.need(1L).getStatus());
        hub.accept(Map.of("eventType", "RequestClosed", "payload", Map.of("requestId", 1, "finalStatus", "FULFILLED", "unitsConfirmed", 1)));
        assertEquals("FULFILLED", hub.need(1L).getStatus());
        assertTrue(hub.openNeeds().isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void samiOnlyReceivesHisAlerts() {
        StepVerifier.create(controller.donorStream(donor(4)).filter(e -> e.data() != null).take(1))
                .then(() -> {
                    hub.accept(created(1, List.of(5)));      // for Ines only
                    hub.accept(created(2, List.of(4, 5)));   // for Sami too
                })
                .assertNext(e -> {
                    assertEquals("alert", e.event());
                    Map<String, Object> need = (Map<String, Object>) ((Map<String, Object>) e.data()).get("need");
                    assertEquals(2L, need.get("requestId"));
                })
                .thenCancel()
                .verify();
    }

    @Test
    @SuppressWarnings("unchecked")
    void publicBoardHasNoHospitalName() {
        StepVerifier.create(controller.publicStream().filter(e -> e.data() != null).take(1))
                .then(() -> hub.accept(created(1, List.of(4))))
                .assertNext(e -> {
                    Map<String, Object> need = (Map<String, Object>) ((Map<String, Object>) e.data()).get("need");
                    assertFalse(need.containsKey("hospitalName"));
                })
                .thenCancel()
                .verify();
    }
}
