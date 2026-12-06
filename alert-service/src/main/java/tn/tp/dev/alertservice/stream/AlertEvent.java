package tn.tp.dev.alertservice.stream;

import java.util.Map;

/**
 * One Kafka event, as alert-service sees it (step 13).
 * Built from the envelope of section 13.5: eventType + the requestId found in the payload.
 */
public record AlertEvent(
        String eventId,
        String eventType,              // RequestCreated, DonorPledged, RequestClosed...
        Long requestId,
        Map<String, Object> payload    // the event's fields (section 7.2), as a map
) {
    /** Reads a number from the payload (JSON numbers can arrive as Integer or Long). */
    public Long getLong(String field) {
        Object v = payload.get(field);
        return v == null ? null : ((Number) v).longValue();
    }

    public String getString(String field) {
        Object v = payload.get(field);
        return v == null ? null : v.toString();
    }
}