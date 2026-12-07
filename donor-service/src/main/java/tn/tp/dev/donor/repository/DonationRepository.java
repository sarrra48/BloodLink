package tn.tp.dev.donor.repository;

import tn.tp.dev.donor.entity.Donation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DonationRepository extends JpaRepository<Donation, Long> {

    List<Donation> findByDonorId(Long donorId);
    List<Donation> findByDonorIdOrderByDonatedAtDesc(Long donorId);
}