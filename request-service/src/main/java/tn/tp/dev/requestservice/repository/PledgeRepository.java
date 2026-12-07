package tn.tp.dev.requestservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.tp.dev.requestservice.model.Pledge;
import tn.tp.dev.requestservice.model.PledgeStatus;

import java.util.List;
import java.util.Optional;

public interface PledgeRepository extends JpaRepository<Pledge, Long> {
    List<Pledge> findByRequestId(Long requestId);
    List<Pledge> findByRequestIdAndStatus(Long requestId, PledgeStatus status);
    long countByRequestIdAndStatus(Long requestId, PledgeStatus status);
    boolean existsByDonorIdAndStatus(Long donorId, PledgeStatus status);
    Optional<Pledge> findByRequestIdAndDonorIdAndStatus(Long requestId, Long donorId, PledgeStatus status);
}
