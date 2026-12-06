package tn.tp.dev.requestservice.event;

/** Payload of DonorPledged / PledgeCancelled / PledgeNoShow (section 7.2). */
public record PledgePayload(
        Long requestId,
        Long pledgeId,
        Long donorId,
        String donorFirstName,
        String bloodType      // the donor's blood type
) {}