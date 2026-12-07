package tn.tp.dev.donor.repository;

import tn.tp.dev.donor.entity.BloodType;
import tn.tp.dev.donor.entity.Donor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DonorRepository extends JpaRepository<Donor, Long> {

    List<Donor> findByBloodTypeInAndAvailableTrue(List<BloodType> bloodTypes);
}