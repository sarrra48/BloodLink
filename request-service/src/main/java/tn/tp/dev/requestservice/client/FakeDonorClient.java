package tn.tp.dev.requestservice.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.tp.dev.requestservice.exception.NotFoundException;

import java.time.LocalDate;
import java.util.List;

/**
 * Stand-in for donor-service until merge day.
 * Returns exactly the data of contract cases 1, 4 and 5 (section 13.9) for the 13.8 donors.
 * Active when donor.client=fake (the default).
 */
@Component
@ConditionalOnProperty(name = "donor.client", havingValue = "fake", matchIfMissing = true)
public class FakeDonorClient implements DonorClient {

    private static final EligibleDonor SAMI = new EligibleDonor(4L, "Sami", "donor1@bloodlink.tn", "A_NEG", 5.0);
    private static final EligibleDonor INES = new EligibleDonor(5L, "Ines", "donor2@bloodlink.tn", "O_NEG", 29.9);

    @Override
    public List<EligibleDonor> findEligible(String bloodType, double lat, double lng, int radiusKm,
                                            String urgency, List<Long> excludeIds) {
        // Contract case 1: Sami then Ines (minus the excluded ones)
        return List.of(SAMI, INES).stream()
                .filter(d -> excludeIds == null || !excludeIds.contains(d.donorId()))
                .toList();
    }

    @Override
    public DonorEligibility checkEligibility(Long donorId) {
        return switch (donorId.intValue()) {
            case 4 -> new DonorEligibility(4L, "Sami", "donor1@bloodlink.tn", "A_NEG", true, List.of(), null);   // case 4
            case 5 -> new DonorEligibility(5L, "Ines", "donor2@bloodlink.tn", "O_NEG", true, List.of(), null);
            case 6 -> new DonorEligibility(6L, "Karim", "donor3@bloodlink.tn", "A_NEG", false,
                    List.of("COOLDOWN"), LocalDate.of(2027, 3, 1));                                               // case 5
            default -> throw new NotFoundException("Donor " + donorId + " not found");
        };
    }
}