package tn.tp.dev.requestservice.event;

/** Payload of RequestProgressUpdated (section 7.2). */
public record ProgressPayload(
        Long requestId,
        int unitsNeeded,
        long unitsPledged,
        long unitsConfirmed
) {}