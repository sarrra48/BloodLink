package tn.tp.dev.requestservice.event;

/** Payload of RequestClosed (section 7.2). finalStatus: FULFILLED, EXPIRED or CANCELLED. */
public record RequestClosedPayload(
        Long requestId,
        String finalStatus,
        long unitsConfirmed
) {}