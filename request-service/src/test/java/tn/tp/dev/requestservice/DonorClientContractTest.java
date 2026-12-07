package tn.tp.dev.requestservice;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import tn.tp.dev.requestservice.client.DonorClient;
import tn.tp.dev.requestservice.dto.DonorEligibility;
import tn.tp.dev.requestservice.dto.EligibleDonor;
import tn.tp.dev.requestservice.exception.ApiException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Consumer side of the contract test, like TP6's CustomerClientTest.
 * Uses donor-service's stubs (installed by mvn install on donor-service). Remove @Disabled on merge day.
 */
@Disabled("Enable on merge day, once donor-service stubs are installed")
@SpringBootTest(properties = {
        "donor.client=real",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.client.simple.instances.donor-service[0].uri=http://localhost:8099"
})
@AutoConfigureStubRunner(ids = "tn.tp.dev:donor-service:+:stubs:8099", stubsMode = StubRunnerProperties.StubsMode.LOCAL)
class DonorClientContractTest {

    @Autowired
    private DonorClient donorClient;

    @Test
    void case1_searchReturnsSamiThenInes() {
        List<EligibleDonor> donors = donorClient.findEligible("A_NEG", 36.8065, 10.1815, 50, null, null);
        assertEquals(List.of(new EligibleDonor(4L, "Sami", "donor1@bloodlink.tn", "A_NEG", 5.0),
                new EligibleDonor(5L, "Ines", "donor2@bloodlink.tn", "O_NEG", 29.9)), donors);
    }

    @Test
    void case2_nobodyInRange() {
        assertTrue(donorClient.findEligible("A_NEG", 36.8065, 10.1815, 1, null, null).isEmpty());
    }

    @Test
    void case3_invalidBloodTypeGivesAnError() {
        assertThrows(ApiException.class, () -> donorClient.findEligible("XX", 36.8065, 10.1815, 20, null, null));
    }

    @Test
    void case4_samiIsEligible() {
        DonorEligibility e = donorClient.checkEligibility(4L, null);
        assertTrue(e.eligible());
        assertEquals("Sami", e.firstName());
    }

    @Test
    void case5_karimIsInCooldown() {
        DonorEligibility e = donorClient.checkEligibility(6L, null);
        assertFalse(e.eligible());
        assertEquals(List.of("COOLDOWN"), e.reasons());
        assertEquals(LocalDate.of(2027, 3, 1), e.nextEligibleDate());
    }
}
