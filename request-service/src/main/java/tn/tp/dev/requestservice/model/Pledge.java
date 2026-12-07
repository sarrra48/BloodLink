package tn.tp.dev.requestservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A donor's promise to come and give blood for a need. */
@Entity
@Table(name = "pledges")
@Getter
@Setter
@NoArgsConstructor
public class Pledge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long requestId;
    private Long donorId;
    private String donorFirstName;
    private String donorEmail;
    @Enumerated(EnumType.STRING)
    private BloodType donorBloodType;

    @Enumerated(EnumType.STRING)
    private PledgeStatus status;
    private Instant createdAt;
}
