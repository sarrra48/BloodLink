package tn.tp.dev.requestservice.client;

import java.time.LocalDate;
import java.util.List;

/** Answer of GET /api/donors/{id}/eligibility (section 13.4). */
public record DonorEligibility(
        Long donorId,
        String firstName,
        String email,
        String bloodType,
        boolean eligible,
        List<String> reasons,
        LocalDate nextEligibleDate
) {}