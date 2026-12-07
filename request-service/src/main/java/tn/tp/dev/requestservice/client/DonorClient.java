package tn.tp.dev.requestservice.client;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import tn.tp.dev.requestservice.dto.DonorEligibility;
import tn.tp.dev.requestservice.dto.EligibleDonor;
import tn.tp.dev.requestservice.exception.ApiException;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Calls B's donor-service, like TP4's order calling customer (RestTemplate + the caller's token).
 * donor.client=fake -> returns the demo donors of section 13.8 (until merge day)
 * donor.client=real -> calls http://donor-service through Eureka
 */
@Component
public class DonorClient {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${donor.client}")
    private String mode;

    private static final String URL = "http://donor-service";

    /** GET /api/donors/eligible (section 13.4). bloodType is a String so the contract test can send "XX". */
    public List<EligibleDonor> findEligible(String bloodType, double lat, double lng, int radiusKm,
                                            String urgency, String token) {
        if (mode.equals("fake")) {
            return List.of(new EligibleDonor(4L, "Sami", "donor1@bloodlink.tn", "A_NEG", 5.0),
                    new EligibleDonor(5L, "Ines", "donor2@bloodlink.tn", "O_NEG", 29.9));
        }
        String url = URL + "/api/donors/eligible?bloodType=" + bloodType + "&lat=" + lat + "&lng=" + lng
                + "&radiusKm=" + radiusKm + (urgency != null ? "&urgency=" + urgency : "");
        EligibleDonor[] donors = call(url, token, EligibleDonor[].class);
        return Arrays.asList(donors);
    }

    /** GET /api/donors/{id}/eligibility (section 13.4). */
    public DonorEligibility checkEligibility(Long donorId, String token) {
        if (mode.equals("fake")) {
            if (donorId == 4) return new DonorEligibility(4L, "Sami", "donor1@bloodlink.tn", "A_NEG", true, List.of(), null);
            if (donorId == 5) return new DonorEligibility(5L, "Ines", "donor2@bloodlink.tn", "O_NEG", true, List.of(), null);
            if (donorId == 6) return new DonorEligibility(6L, "Karim", "donor3@bloodlink.tn", "A_NEG", false,
                    List.of("COOLDOWN"), LocalDate.of(2027, 3, 1));
            throw new ApiException(HttpStatus.NOT_FOUND, "Donor " + donorId + " not found");
        }
        return call(URL + "/api/donors/" + donorId + "/eligibility", token, DonorEligibility.class);
    }

    /** GET with the caller's token; donor-service errors become a clear ApiException. */
    private <T> T call(String url, String token, Class<T> type) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) headers.set(HttpHeaders.AUTHORIZATION, token);
        try {
            return restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<Void>(headers), type).getBody();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Donor not found");
        } catch (HttpClientErrorException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "donor-service refused the call (" + e.getStatusCode().value() + ")");
        } catch (Exception e) {
            // donor-service down, or not registered in Eureka
            throw new ApiException(HttpStatus.BAD_GATEWAY, "donor-service is unreachable");
        }
    }
}
