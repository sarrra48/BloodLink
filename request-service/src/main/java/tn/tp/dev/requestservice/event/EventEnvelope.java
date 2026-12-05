package tn.tp.dev.requestservice.event;

import java.time.Instant;

/** The envelope every Kafka message is wrapped in (section 7.1 / 13.5). */
public record EventEnvelope(
        String eventId,      // UUID, unique per event
        String eventType,    // e.g. "RequestCreated": consumers switch on it
        Instant occurredAt,
        int version,         // always 1
        Object payload       // the event's own fields (section 7.2)
) {}