package tn.tp.dev.donor;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.context.WebApplicationContext;
import tn.tp.dev.donor.dto.EligibilityResponse;
import tn.tp.dev.donor.dto.EligibleDonorResponse;
import tn.tp.dev.donor.entity.BloodType;
import tn.tp.dev.donor.entity.IneligibilityReason;
import tn.tp.dev.donor.service.EligibilityService;
import tn.tp.dev.donor.service.EligibleDonorService;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/** Base class of the generated contract tests: services are mocked with the data of section 13.8 / 13.9. */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.kafka.listener.auto-startup=false"
})
@WithMockUser(roles = "HOSPITAL")
public abstract class BaseClass {

    @Autowired
    WebApplicationContext context;

    @MockitoBean
    EligibleDonorService eligibleDonorService;

    @MockitoBean
    EligibilityService eligibilityService;

    @BeforeEach
    void setup() {
        RestAssuredMockMvc.webAppContextSetup(context, springSecurity());

        EligibleDonorResponse sami = new EligibleDonorResponse(4L, "Sami", "donor1@bloodlink.tn", BloodType.A_NEG, 5.0);
        EligibleDonorResponse ines = new EligibleDonorResponse(5L, "Ines", "donor2@bloodlink.tn", BloodType.O_NEG, 29.9);

        // case 1: radiusKm 50
        when(eligibleDonorService.searchEligibleDonors(
                eq(BloodType.A_NEG), anyDouble(), anyDouble(), eq(50), any(), any(), anyInt()))
                .thenReturn(List.of(sami, ines));

        // case 2: radiusKm 1
        when(eligibleDonorService.searchEligibleDonors(
                eq(BloodType.A_NEG), anyDouble(), anyDouble(), eq(1), any(), any(), anyInt()))
                .thenReturn(List.of());

        // case 4: donor 4
        when(eligibilityService.checkEligibilityById(4L)).thenReturn(new EligibilityResponse(
                4L, "Sami", "donor1@bloodlink.tn", BloodType.A_NEG, true, List.of(), null));

        // case 5: donor 6
        when(eligibilityService.checkEligibilityById(6L)).thenReturn(new EligibilityResponse(
                6L, "Karim", "donor3@bloodlink.tn", BloodType.A_NEG, false,
                List.of(IneligibilityReason.COOLDOWN), LocalDate.of(2027, 3, 1)));
    }
}
