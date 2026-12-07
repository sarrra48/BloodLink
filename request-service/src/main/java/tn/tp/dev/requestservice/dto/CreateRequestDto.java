package tn.tp.dev.requestservice.dto;

import jakarta.validation.constraints.*;
import tn.tp.dev.requestservice.model.BloodType;
import tn.tp.dev.requestservice.model.Urgency;

import java.time.Instant;

/** Body of POST /api/requests (the hospital's identity comes from the token, not from here). */
public record CreateRequestDto(
        @NotNull BloodType bloodType,
        @NotNull @Min(1) @Max(10) Integer unitsNeeded,
        @NotNull Urgency urgency,
        @NotBlank String city,
        @NotNull Double lat,
        @NotNull Double lng,
        @NotNull @Future Instant deadline
) {}
