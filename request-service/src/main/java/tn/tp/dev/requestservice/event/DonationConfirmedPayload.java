package tn.tp.dev.requestservice.event;

import java.time.Instant;

/** Payload of DonationConfirmed (section 7.2 / 13.5) - consumed by B's donor-service. */
public record DonationConfirmedPayload(
        Long donationId,      // = the pledge id
        Long donorId,
        Long requestId,
        Long hospitalId,
        String hospitalName,
        String bloodType,     // the donor's blood type
        Instant donatedAt
) {}