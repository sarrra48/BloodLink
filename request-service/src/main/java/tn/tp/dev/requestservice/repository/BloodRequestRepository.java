package tn.tp.dev.requestservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.tp.dev.requestservice.model.BloodRequest;
import tn.tp.dev.requestservice.model.RequestStatus;
import java.util.List;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {
    List<BloodRequest> findByHospitalId(Long hospitalId);   // a hospital's own needs
    List<BloodRequest> findByStatus(RequestStatus status);  // e.g. the OPEN needs for donors
}