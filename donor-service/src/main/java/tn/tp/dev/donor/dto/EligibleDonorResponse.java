package tn.tp.dev.donor.dto;

import tn.tp.dev.donor.entity.BloodType;

public record EligibleDonorResponse(
        Long donorId,
        String firstName,
        String email,
        BloodType bloodType,
        double distanceKm
) {
}