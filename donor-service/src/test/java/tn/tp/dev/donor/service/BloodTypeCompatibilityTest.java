package tn.tp.dev.donor.service;

import org.junit.jupiter.api.Test;
import tn.tp.dev.donor.entity.BloodType;

import static org.assertj.core.api.Assertions.assertThat;
import static tn.tp.dev.donor.entity.BloodType.*;

class BloodTypeCompatibilityTest {

    @Test
    void aPosAcceptsONeg() {
        assertThat(A_POS.getCompatibleDonorTypes()).contains(O_NEG, O_POS, A_NEG, A_POS);
    }

    @Test
    void oNegAcceptsOnlyONeg() {
        assertThat(O_NEG.getCompatibleDonorTypes()).containsExactly(O_NEG);
    }

    @Test
    void abPosAcceptsEveryone() {
        assertThat(AB_POS.getCompatibleDonorTypes()).containsExactlyInAnyOrder(BloodType.values());
    }

    @Test
    void aNegAcceptsANegAndONegOnly() {
        assertThat(A_NEG.getCompatibleDonorTypes()).containsExactlyInAnyOrder(A_NEG, O_NEG);
    }
}
