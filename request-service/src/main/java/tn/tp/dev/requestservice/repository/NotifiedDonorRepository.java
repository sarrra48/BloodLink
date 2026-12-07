package tn.tp.dev.requestservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.tp.dev.requestservice.model.NotifiedDonor;

public interface NotifiedDonorRepository extends JpaRepository<NotifiedDonor, Long> {
}
