package tn.tp.dev.requestservice.event;

import java.time.Instant;
import java.util.List;

/** Payload of RequestCreated (section 7.2). */
public record RequestCreatedPayload(
        Long requestId,
        Long hospitalId,
        String hospitalName,
        String bloodType,
        int unitsNeeded,
        String urgency,
        String city,
        double lat,
        double lng,
        Instant deadline,
        List<Long> notifiedDonorIds
) {}