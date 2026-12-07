package tn.tp.dev.alertservice.stream;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The heart of alert-service:
 * - "needs": the memory, requestId -> latest state of the need;
 * - "sink": the radio station, every connected browser listens to it.
 * An event is a Map: {"eventType": "RequestCreated", "payload": {...}} (the envelope of section 13.5).
 */
@Component
public class AlertHub {

    // multicast = many listeners; directBestEffort = keeps working when nobody listens
    private final Sinks.Many<Map<String, Object>> sink = Sinks.many().multicast().directBestEffort();

    private final Map<Long, NeedState> needs = new ConcurrentHashMap<>();

    /** Called for every Kafka event: update the memory, then broadcast. */
    public void accept(Map<String, Object> event) {
        updateMemory(event);
        sink.tryEmitNext(event);
    }

    /** The live stream of all events. */
    public Flux<Map<String, Object>> events() {
        return sink.asFlux();
    }

    public NeedState need(Long requestId) {
        return requestId == null ? null : needs.get(requestId);
    }

    public List<NeedState> openNeeds() {
        List<NeedState> open = new ArrayList<>();
        for (NeedState n : needs.values()) {
            if ("OPEN".equals(n.getStatus())) open.add(n);
        }
        return open;
    }

    // ------------------------------------------------------------------ helpers for the Map events

    @SuppressWarnings("unchecked")
    public static Map<String, Object> payload(Map<String, Object> event) {
        return (Map<String, Object>) event.get("payload");
    }

    public static String type(Map<String, Object> event) {
        return (String) event.get("eventType");
    }

    /** JSON numbers arrive as Integer or Long: this always gives a Long. */
    public static Long number(Map<String, Object> payload, String field) {
        Object v = payload.get(field);
        return v == null ? null : ((Number) v).longValue();
    }

    public static Long requestId(Map<String, Object> event) {
        return number(payload(event), "requestId");
    }

    private void updateMemory(Map<String, Object> event) {
        Map<String, Object> p = payload(event);
        Long id = requestId(event);
        if (id == null) return;

        switch (type(event)) {
            case "RequestCreated" -> {
                NeedState n = new NeedState();
                n.setRequestId(id);
                n.setHospitalId(number(p, "hospitalId"));
                n.setHospitalName((String) p.get("hospitalName"));
                n.setBloodType((String) p.get("bloodType"));
                n.setUrgency((String) p.get("urgency"));
                n.setCity((String) p.get("city"));
                n.setUnitsNeeded(number(p, "unitsNeeded").intValue());
                n.setStatus("OPEN");
                for (Object donorId : (List<?>) p.get("notifiedDonorIds")) {
                    n.getNotifiedDonorIds().add(((Number) donorId).longValue());
                }
                needs.put(id, n);
            }
            case "RequestProgressUpdated" -> {
                NeedState n = needs.get(id);
                if (n != null) {
                    n.setUnitsPledged(number(p, "unitsPledged"));
                    n.setUnitsConfirmed(number(p, "unitsConfirmed"));
                }
            }
            case "RequestClosed" -> {
                NeedState n = needs.get(id);
                if (n != null) {
                    n.setStatus((String) p.get("finalStatus"));
                    n.setUnitsConfirmed(number(p, "unitsConfirmed"));
                }
            }
            default -> { }   // pledge events: nothing to remember
        }
    }
}
