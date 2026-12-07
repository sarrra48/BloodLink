package tn.tp.dev.requestservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.tp.dev.requestservice.model.BloodType;
import tn.tp.dev.requestservice.model.RequestStatus;
import tn.tp.dev.requestservice.model.Urgency;

import java.time.Instant;
import java.util.List;

/** A need as shown by the API, with its counts ("pledges" only in the detail). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RequestResponse(Long id, Long hospitalId, String hospitalName, BloodType bloodType, int unitsNeeded,
                              Urgency urgency, String city, double lat, double lng, Instant deadline,
                              RequestStatus status, int currentRadiusKm, int escalationWave, Instant createdAt,
                              Instant closedAt, long unitsPledged, long unitsConfirmed, List<PledgeResponse> pledges) {
}
