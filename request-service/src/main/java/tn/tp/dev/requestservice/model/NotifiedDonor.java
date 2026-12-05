package tn.tp.dev.requestservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notified_donors")
@Getter
@Setter
@NoArgsConstructor
public class NotifiedDonor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long requestId;
    private Long donorId;
    private int wave;

    public NotifiedDonor(Long requestId, Long donorId, int wave) {
        this.requestId = requestId;
        this.donorId = donorId;
        this.wave = wave;
    }

}