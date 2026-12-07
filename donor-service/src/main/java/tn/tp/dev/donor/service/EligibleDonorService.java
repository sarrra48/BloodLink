package tn.tp.dev.donor.service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import tn.tp.dev.donor.dto.EligibleDonorResponse;
import tn.tp.dev.donor.entity.BloodType;
import tn.tp.dev.donor.entity.Donor;
import tn.tp.dev.donor.repository.DonorRepository;

@Service
public class EligibleDonorService {

    private final DonorRepository donorRepository;
    private final EligibilityService eligibilityService;

    public EligibleDonorService(
            DonorRepository donorRepository,
            EligibilityService eligibilityService) {
        this.donorRepository = donorRepository;
        this.eligibilityService = eligibilityService;
    }

    public List<EligibleDonorResponse> searchEligibleDonors(
            BloodType bloodType,
            double lat,
            double lng,
            int radiusKm,
            String urgency,
            Set<Long> excludeIds,
            int limit) {

        // 1. Get compatible donor blood types
        List<BloodType> compatibleTypes =
                bloodType.getCompatibleDonorTypes();

        // 2. Load available donors with compatible blood types
        List<Donor> donors =
                donorRepository.findByBloodTypeInAndAvailableTrue(
                        compatibleTypes);

        // 3–5. Check eligibility, calculate distance and exclude IDs
        List<EligibleDonorResponse> results = donors.stream()
                .filter(donor -> !excludeIds.contains(donor.getId()))
                .filter(donor ->
                        eligibilityService.checkEligibility(donor).eligible())
                .map(donor -> {
                    double distance = calculateDistance(
                            lat, lng, donor.getLat(), donor.getLng());

                    double roundedDistance =
                            Math.round(distance * 10.0) / 10.0;

                    return new EligibleDonorResponse(
                            donor.getId(),
                            donor.getFirstName(),
                            donor.getEmail(),
                            donor.getBloodType(),
                            roundedDistance
                    );
                })
                .filter(donor -> donor.distanceKm() <= radiusKm)
                .toList();

        // 6. Rank donors
        Comparator<EligibleDonorResponse> comparator =
                Comparator.comparingInt(donor ->
                        donor.bloodType() == bloodType ? 0 : 1);

        if (!bloodType.equals(BloodType.O_NEG)
                && !"CRITICAL".equalsIgnoreCase(urgency)) {

            comparator = comparator.thenComparingInt(donor ->
                    donor.bloodType() == BloodType.O_NEG ? 1 : 0);
        }

        comparator = comparator.thenComparingDouble(
                EligibleDonorResponse::distanceKm);

        // 7. Sort and apply limit
        return results.stream()
                .sorted(comparator)
                .limit(limit)
                .toList();
    }

    private double calculateDistance(
            double lat1, double lng1,
            double lat2, double lng2) {

        final double EARTH_RADIUS_KM = 6371.0;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lngDistance = Math.toRadians(lng2 - lng1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(lngDistance / 2)
                * Math.sin(lngDistance / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }
}