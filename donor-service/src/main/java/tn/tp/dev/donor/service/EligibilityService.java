package tn.tp.dev.donor.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import tn.tp.dev.common.error.NotFoundException;
import tn.tp.dev.donor.dto.EligibilityResponse;
import tn.tp.dev.donor.repository.DonorRepository;
import tn.tp.dev.donor.entity.Donor;
import tn.tp.dev.donor.entity.IneligibilityReason;
import tn.tp.dev.donor.entity.Sex;

@Service
public class EligibilityService {

    private final int maleCooldownDays;
    private final int femaleCooldownDays;
    private final DonorRepository donorRepository;

    public EligibilityService(@Value("${donor.cooldown.male-days}") int maleCooldownDays,
                              @Value("${donor.cooldown.female-days}") int femaleCooldownDays,
                              DonorRepository donorRepository) {
        this.maleCooldownDays = maleCooldownDays;
        this.femaleCooldownDays = femaleCooldownDays;
        this.donorRepository = donorRepository;
    }

    public EligibilityResponse checkEligibilityById(Long donorId) {
        Donor donor = donorRepository.findById(donorId)
                .orElseThrow(() -> new NotFoundException("Donor not found"));
        return checkEligibility(donor);
    }

    public EligibilityResponse checkEligibility(Donor donor) {

        List<IneligibilityReason> reasons = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalDate nextEligibleDate = null;

        // 1. Age rule
        int age = donor.getBirthDate().until(today).getYears();

        if (age < 18 || age > 65) {
            reasons.add(IneligibilityReason.AGE);
        }

        // 2. Weight rule
        if (donor.getWeightKg() < 50) {
            reasons.add(IneligibilityReason.WEIGHT);
        }

        // 3. Donation cooldown rule
        if (donor.getLastDonationAt() != null) {

            int cooldownDays = donor.getSex() == Sex.MALE
                    ? maleCooldownDays
                    : femaleCooldownDays;

            LocalDate cooldownEnd = donor.getLastDonationAt()
                    .toLocalDate()
                    .plusDays(cooldownDays);

            if (cooldownEnd.isAfter(today)) {
                reasons.add(IneligibilityReason.COOLDOWN);
                nextEligibleDate = cooldownEnd;
            }
        }

        // 4. Availability rule
        if (!donor.isAvailable()) {
            reasons.add(IneligibilityReason.UNAVAILABLE);
        }

        boolean eligible = reasons.isEmpty();

        return new EligibilityResponse(
                donor.getId(),
                donor.getFirstName(),
                donor.getEmail(),
                donor.getBloodType(),
                eligible,
                reasons,
                nextEligibleDate
        );
    }
}