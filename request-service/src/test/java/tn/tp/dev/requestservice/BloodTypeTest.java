package tn.tp.dev.requestservice;

import org.junit.jupiter.api.Test;
import tn.tp.dev.requestservice.model.BloodType;

import static org.junit.jupiter.api.Assertions.*;

/** The compatibility table of section 4.1. */
class BloodTypeTest {

    @Test
    void oNegIsTheUniversalDonor() {
        for (BloodType patient : BloodType.values()) {
            assertTrue(patient.canReceiveFrom(BloodType.O_NEG));
        }
    }

    @Test
    void oNegPatientOnlyAcceptsONeg() {
        assertFalse(BloodType.O_NEG.canReceiveFrom(BloodType.A_NEG));
    }

    @Test
    void aNegAcceptsOnlyANegAndONeg() {
        assertTrue(BloodType.A_NEG.canReceiveFrom(BloodType.A_NEG));
        assertTrue(BloodType.A_NEG.canReceiveFrom(BloodType.O_NEG));
        assertFalse(BloodType.A_NEG.canReceiveFrom(BloodType.A_POS));
    }
}
