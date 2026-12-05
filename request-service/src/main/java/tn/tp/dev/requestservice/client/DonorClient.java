package tn.tp.dev.requestservice.client;

import java.util.List;

/**
 * What request-service needs from donor-service (B's service).
 * Two implementations: FakeDonorClient now (step 7), RealDonorClient on merge day (step 11).
 * bloodType is a String and radiusKm a whole number, so the contract test can send "XX" and "50" exactly.
 */
public interface DonorClient {

    /** GET /api/donors/eligible: compatible, eligible donors around (lat, lng), already ranked. */
    List<EligibleDonor> findEligible(String bloodType, double lat, double lng, int radiusKm,
                                     String urgency, List<Long> excludeIds);

    /** GET /api/donors/{id}/eligibility: can this donor give blood now? */
    DonorEligibility checkEligibility(Long donorId);
}
