package tn.tp.dev.requestservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** An urgent need published by a hospital. */
@Entity
@Table(name = "blood_requests")
@Getter
@Setter
@NoArgsConstructor
public class BloodRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // who: copied from the hospital's token
    private Long hospitalId;
    private String hospitalName;
    private String hospitalEmail;

    // what: from the request body
    @Enumerated(EnumType.STRING)
    private BloodType bloodType;
    private int unitsNeeded;
    @Enumerated(EnumType.STRING)
    private Urgency urgency;
    private String city;
    private double lat;
    private double lng;
    private Instant deadline;

    // state
    @Enumerated(EnumType.STRING)
    private RequestStatus status;
    private int currentRadiusKm;
    private int escalationWave;
    private Instant createdAt;
    private Instant closedAt;
}
