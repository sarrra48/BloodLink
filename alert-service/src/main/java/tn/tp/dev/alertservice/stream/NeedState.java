package tn.tp.dev.alertservice.stream;

import lombok.Data;

import java.util.HashSet;
import java.util.Set;

/**
 * What alert-service remembers about one need ("latest info"), built only from Kafka events.
 * Used to send the current state when someone connects (step 14) and to check who owns a need.
 */
@Data
public class NeedState {
    private Long requestId;
    private Long hospitalId;
    private String hospitalName;
    private String bloodType;
    private String urgency;
    private String city;
    private int unitsNeeded;
    private long unitsPledged;
    private long unitsConfirmed;
    private String status;                          // OPEN, FULFILLED, EXPIRED, CANCELLED
    private Set<Long> notifiedDonorIds = new HashSet<>();
}