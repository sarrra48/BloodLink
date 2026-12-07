package tn.tp.dev.donor.dto;

import java.time.LocalDate;
import java.util.List;

import tn.tp.dev.donor.entity.BloodType;
import tn.tp.dev.donor.entity.IneligibilityReason;

public record EligibilityResponse(
        Long donorId,
        String firstName,
        String email,
        BloodType bloodType,
        boolean eligible,
        List<IneligibilityReason> reasons,
        LocalDate nextEligibleDate
) {
}

