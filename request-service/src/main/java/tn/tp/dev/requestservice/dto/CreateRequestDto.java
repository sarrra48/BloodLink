package tn.tp.dev.requestservice.dto;

import jakarta.validation.constraints.*;
import tn.tp.dev.requestservice.model.BloodType;
import tn.tp.dev.requestservice.model.Urgency;

import java.time.Instant;

/**
 * Body of POST /api/requests. Only what the hospital types:
 * hospitalId / name / email come from the token, never from here.
 */
public record CreateRequestDto(
        @NotNull BloodType bloodType,
        @NotNull @Min(1) @Max(10) Integer unitsNeeded,
        @NotNull Urgency urgency,
        @NotBlank String city,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng,
        @NotNull @Future Instant deadline
) {}