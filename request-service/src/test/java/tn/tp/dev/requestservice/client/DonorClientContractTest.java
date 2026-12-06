package tn.tp.dev.requestservice.client;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Consumer side of the contract test (step 11), like TP6's CustomerClientTest.
 * Uses B's donor-service stubs: they exist only after the merge (mvn install at the root).
 * Remove @Disabled on merge day.
 */
@Disabled("Enable on merge day, once donor-service stubs are installed")
@SpringBootTest(properties = {
        "donor.client=real",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.client.simple.instances.donor-service[0].uri=http://localhost:8099"
})
@AutoConfigureStubRunner(
        ids = "tn.tp.dev:donor-service:+:stubs:8099",
        stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
class DonorClientContractTest {

    @Autowired
    private DonorClient donorClient;

    @Test
    void case1_searchReturnsSamiThenInes() {
        List<EligibleDonor> donors = donorClient.findEligible("A_NEG", 36.8065, 10.1815, 50, null, null);
        assertEquals(2, donors.size());
        assertEquals(new EligibleDonor(4L, "Sami", "donor1@bloodlink.tn", "A_NEG", 5.0), donors.get(0));
        assertEquals(new EligibleDonor(5L, "Ines", "donor2@bloodlink.tn", "O_NEG", 29.9), donors.get(1));
    }

    @Test
    void case2_nobodyInRangeReturnsEmptyList() {
        assertTrue(donorClient.findEligible("A_NEG", 36.8065, 10.1815, 1, null, null).isEmpty());
    }

    @Test
    void case3_invalidBloodTypeThrowsClearError() {
        assertThrows(DonorServiceException.class,
                () -> donorClient.findEligible("XX", 36.8065, 10.1815, 20, null, null));
    }

    @Test
    void case4_samiIsEligible() {
        DonorEligibility e = donorClient.checkEligibility(4L);
        assertTrue(e.eligible());
        assertEquals("Sami", e.firstName());
        assertEquals("A_NEG", e.bloodType());
        assertTrue(e.reasons().isEmpty());
        assertNull(e.nextEligibleDate());
    }

    @Test
    void case5_karimIsInCooldown() {
        DonorEligibility e = donorClient.checkEligibility(6L);
        assertFalse(e.eligible());
        assertEquals(List.of("COOLDOWN"), e.reasons());
        assertEquals(LocalDate.of(2027, 3, 1), e.nextEligibleDate());
    }
}