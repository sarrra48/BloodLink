package tn.tp.dev.alertservice.stream;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * What a stream sends about a need (step 14). No donor ids, no emails.
 * hospitalName is left out (null) on the public board.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NeedView(
        Long requestId,
        String hospitalName,
        String bloodType,
        String urgency,
        String city,
        int unitsNeeded,
        long unitsPledged,
        long unitsConfirmed,
        String status
) {
    public static NeedView of(NeedState n) {
        return new NeedView(n.getRequestId(), n.getHospitalName(), n.getBloodType(), n.getUrgency(), n.getCity(),
                n.getUnitsNeeded(), n.getUnitsPledged(), n.getUnitsConfirmed(), n.getStatus());
    }

    /** Public board: same thing without the hospital name (section 5.2: anonymized). */
    public static NeedView anonymous(NeedState n) {
        return new NeedView(n.getRequestId(), null, n.getBloodType(), n.getUrgency(), n.getCity(),
                n.getUnitsNeeded(), n.getUnitsPledged(), n.getUnitsConfirmed(), n.getStatus());
    }
}