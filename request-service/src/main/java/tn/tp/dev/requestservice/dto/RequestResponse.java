package tn.tp.dev.requestservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tn.tp.dev.requestservice.model.*;

import java.time.Instant;
import java.util.List;

/**
 * A need as returned by the API.
 * In the list, "pledges" is left out (null); in the detail it contains the pledges.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RequestResponse(
        Long id,
        Long hospitalId,
        String hospitalName,
        BloodType bloodType,
        int unitsNeeded,
        Urgency urgency,
        String city,
        double lat,
        double lng,
        Instant deadline,
        RequestStatus status,
        int currentRadiusKm,
        int escalationWave,
        Instant createdAt,
        Instant closedAt,
        long unitsPledged,
        long unitsConfirmed,
        List<PledgeResponse> pledges
) {
    public static RequestResponse from(BloodRequest r, long pledged, long confirmed, List<PledgeResponse> pledges) {
        return new RequestResponse(r.getId(), r.getHospitalId(), r.getHospitalName(), r.getBloodType(),
                r.getUnitsNeeded(), r.getUrgency(), r.getCity(), r.getLat(), r.getLng(), r.getDeadline(),
                r.getStatus(), r.getCurrentRadiusKm(), r.getEscalationWave(), r.getCreatedAt(), r.getClosedAt(),
                pledged, confirmed, pledges);
    }
}