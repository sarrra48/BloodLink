package tn.tp.dev.requestservice.dto;

import tn.tp.dev.requestservice.model.BloodType;
import tn.tp.dev.requestservice.model.Pledge;
import tn.tp.dev.requestservice.model.PledgeStatus;

import java.time.Instant;

/** A pledge as shown by the API (no email). */
public record PledgeResponse(Long id, Long donorId, String donorFirstName, BloodType donorBloodType,
                             PledgeStatus status, Instant createdAt) {

    public static PledgeResponse from(Pledge p) {
        return new PledgeResponse(p.getId(), p.getDonorId(), p.getDonorFirstName(), p.getDonorBloodType(),
                p.getStatus(), p.getCreatedAt());
    }
}
