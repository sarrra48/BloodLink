package tn.tp.dev.alertservice.stream;

import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests the memory (needs map) and the live stream of AlertHub, without Kafka (like TP7's reactor-test). */
class AlertHubTest {

    private final AlertHub hub = new AlertHub();

    private static AlertEvent created(long id) {
        return new AlertEvent("e" + id, "RequestCreated", id, Map.of(
                "requestId", id, "hospitalId", 2, "hospitalName", "CHU Tunis", "bloodType", "A_NEG",
                "urgency", "CRITICAL", "city", "Tunis", "unitsNeeded", 2, "notifiedDonorIds", List.of(4, 5)));
    }

    @Test
    void requestCreatedIsRemembered() {
        hub.accept(created(1));
        NeedState n = hub.need(1L).orElseThrow();
        assertEquals("OPEN", n.getStatus());
        assertEquals(2L, n.getHospitalId());
        assertTrue(n.getNotifiedDonorIds().containsAll(List.of(4L, 5L)));
    }

    @Test
    void progressAndCloseUpdateTheMemory() {
        hub.accept(created(1));
        hub.accept(new AlertEvent("e2", "RequestProgressUpdated", 1L,
                Map.of("requestId", 1, "unitsNeeded", 2, "unitsPledged", 1, "unitsConfirmed", 1)));
        assertEquals(1, hub.need(1L).orElseThrow().getUnitsConfirmed());

        hub.accept(new AlertEvent("e3", "RequestClosed", 1L,
                Map.of("requestId", 1, "finalStatus", "FULFILLED", "unitsConfirmed", 2)));
        assertEquals("FULFILLED", hub.need(1L).orElseThrow().getStatus());
        assertTrue(hub.openNeeds().isEmpty());
    }

    @Test
    void connectedListenersReceiveLiveEvents() {
        StepVerifier.create(hub.events().take(2))
                .then(() -> { hub.accept(created(1)); hub.accept(created(2)); })
                .assertNext(e -> assertEquals(1L, e.requestId()))
                .assertNext(e -> assertEquals(2L, e.requestId()))
                .verifyComplete();
    }
}