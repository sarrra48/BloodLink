package tn.tp.dev.requestservice.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Step 15: the compatibility table of section 4.1. */
class BloodTypeTest {

    @Test
    void oNegIsTheUniversalDonor() {
        for (BloodType patient : BloodType.values()) {
            assertTrue(patient.canReceiveFrom(BloodType.O_NEG), patient + " should accept O_NEG");
        }
    }

    @Test
    void oNegPatientOnlyAcceptsONeg() {
        assertEquals(1, BloodType.O_NEG.compatibleDonors().size());
        assertFalse(BloodType.O_NEG.canReceiveFrom(BloodType.A_NEG));
    }

    @Test
    void abPosAcceptsEveryone() {
        assertEquals(BloodType.values().length, BloodType.AB_POS.compatibleDonors().size());
    }

    @Test
    void aNegAcceptsOnlyANegAndONeg() {
        assertTrue(BloodType.A_NEG.canReceiveFrom(BloodType.A_NEG));
        assertTrue(BloodType.A_NEG.canReceiveFrom(BloodType.O_NEG));
        assertFalse(BloodType.A_NEG.canReceiveFrom(BloodType.A_POS));
        assertFalse(BloodType.A_NEG.canReceiveFrom(BloodType.B_NEG));
    }
}
