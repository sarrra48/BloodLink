package tn.tp.dev.donor.service;

import org.junit.jupiter.api.Test;
import tn.tp.dev.donor.dto.EligibilityResponse;
import tn.tp.dev.donor.entity.BloodType;
import tn.tp.dev.donor.entity.Donor;
import tn.tp.dev.donor.entity.IneligibilityReason;
import tn.tp.dev.donor.entity.Sex;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EligibilityServiceTest {

    private final EligibilityService service = new EligibilityService(90, 120, null);

    private Donor donor(Sex sex, int ageYears, double weight, boolean available, LocalDateTime lastDonation) {
        Donor d = new Donor();
        d.setId(1L);
        d.setFirstName("Test");
        d.setEmail("t@bloodlink.tn");
        d.setSex(sex);
        d.setBirthDate(LocalDate.now().minusYears(ageYears));
        d.setWeightKg(weight);
        d.setBloodType(BloodType.A_NEG);
        d.setAvailable(available);
        d.setLastDonationAt(lastDonation);
        return d;
    }

    @Test
    void eligibleDonor() {
        EligibilityResponse r = service.checkEligibility(donor(Sex.MALE, 30, 70, true, null));
        assertThat(r.eligible()).isTrue();
        assertThat(r.reasons()).isEmpty();
        assertThat(r.nextEligibleDate()).isNull();
    }

    @Test
    void tooYoungOrTooOldGivesAge() {
        assertThat(service.checkEligibility(donor(Sex.MALE, 17, 70, true, null)).reasons())
                .containsExactly(IneligibilityReason.AGE);
        assertThat(service.checkEligibility(donor(Sex.MALE, 66, 70, true, null)).reasons())
                .containsExactly(IneligibilityReason.AGE);
    }

    @Test
    void lightDonorGivesWeight() {
        assertThat(service.checkEligibility(donor(Sex.FEMALE, 30, 49, true, null)).reasons())
                .containsExactly(IneligibilityReason.WEIGHT);
    }

    @Test
    void unavailableDonorGivesUnavailable() {
        assertThat(service.checkEligibility(donor(Sex.MALE, 30, 70, false, null)).reasons())
                .containsExactly(IneligibilityReason.UNAVAILABLE);
    }

    @Test
    void maleCooldownIs90Days() {
        LocalDateTime last = LocalDateTime.now().minusDays(20);
        EligibilityResponse r = service.checkEligibility(donor(Sex.MALE, 30, 70, true, last));
        assertThat(r.reasons()).containsExactly(IneligibilityReason.COOLDOWN);
        assertThat(r.nextEligibleDate()).isEqualTo(last.toLocalDate().plusDays(90));

        assertThat(service.checkEligibility(
                donor(Sex.MALE, 30, 70, true, LocalDateTime.now().minusDays(91))).eligible()).isTrue();
    }

    @Test
    void femaleCooldownIs120Days() {
        // 100 days ago: a woman is still in cooldown, a man would not be
        LocalDateTime last = LocalDateTime.now().minusDays(100);
        EligibilityResponse r = service.checkEligibility(donor(Sex.FEMALE, 30, 60, true, last));
        assertThat(r.reasons()).containsExactly(IneligibilityReason.COOLDOWN);
        assertThat(r.nextEligibleDate()).isEqualTo(last.toLocalDate().plusDays(120));

        assertThat(service.checkEligibility(donor(Sex.MALE, 30, 70, true, last)).eligible()).isTrue();
        assertThat(service.checkEligibility(
                donor(Sex.FEMALE, 30, 60, true, LocalDateTime.now().minusDays(121))).eligible()).isTrue();
    }
}
