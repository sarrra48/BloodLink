package tn.tp.dev.requestservice.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Remembers which donor was alerted for which need. */
@Entity
@Table(name = "notified_donors")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotifiedDonor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long requestId;
    private Long donorId;
    private int wave;
}
