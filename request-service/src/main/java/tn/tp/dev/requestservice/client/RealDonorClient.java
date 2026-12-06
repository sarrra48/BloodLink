package tn.tp.dev.requestservice.client;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tn.tp.dev.requestservice.exception.NotFoundException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Calls B's donor-service through Eureka (step 11). Active when donor.client=real.
 * Like TP4's order calling customer: the caller's Authorization header is forwarded.
 */
@Component
@ConditionalOnProperty(name = "donor.client", havingValue = "real")
public class RealDonorClient implements DonorClient {

    private final RestClient restClient;

    /** @LoadBalanced here = "give me the load-balanced builder", not the @Primary one. */
    public RealDonorClient(@LoadBalanced RestClient.Builder loadBalancedBuilder) {
        this.restClient = loadBalancedBuilder.baseUrl("http://donor-service").build();
    }

    @Override
    public List<EligibleDonor> findEligible(String bloodType, double lat, double lng, int radiusKm,
                                            String urgency, List<Long> excludeIds) {
        try {
            return restClient.get()
                    .uri(uri -> {
                        uri.path("/api/donors/eligible")
                                .queryParam("bloodType", bloodType)
                                .queryParam("lat", lat)
                                .queryParam("lng", lng)
                                .queryParam("radiusKm", radiusKm);
                        if (urgency != null) {
                            uri.queryParam("urgency", urgency);
                        }
                        if (excludeIds != null && !excludeIds.isEmpty()) {
                            uri.queryParam("excludeIds", excludeIds.stream().map(String::valueOf)
                                    .collect(Collectors.joining(",")));
                        }
                        return uri.build();
                    })
                    .headers(this::forwardToken)
                    .retrieve()
                    .onStatus(s -> s.isError(), (req, res) -> {
                        throw new DonorServiceException("donor-service refused the search (" + res.getStatusCode().value() + ")");
                    })
                    .body(new ParameterizedTypeReference<List<EligibleDonor>>() {});
        } catch (ResourceAccessException | IllegalStateException e) {
            // ResourceAccessException: donor-service is down
            // IllegalStateException: donor-service is not registered in Eureka ("No instances available")
            throw new DonorServiceException("donor-service is unreachable");
        }
    }

    @Override
    public DonorEligibility checkEligibility(Long donorId) {
        try {
            return restClient.get()
                    .uri("/api/donors/{id}/eligibility", donorId)
                    .headers(this::forwardToken)
                    .retrieve()
                    .onStatus(s -> s.value() == HttpStatus.NOT_FOUND.value(), (req, res) -> {
                        throw new NotFoundException("Donor " + donorId + " not found");
                    })
                    .onStatus(s -> s.isError(), (req, res) -> {
                        throw new DonorServiceException("donor-service refused the eligibility check (" + res.getStatusCode().value() + ")");
                    })
                    .body(DonorEligibility.class);
        } catch (ResourceAccessException | IllegalStateException e) {
            // ResourceAccessException: donor-service is down
            // IllegalStateException: donor-service is not registered in Eureka ("No instances available")
            throw new DonorServiceException("donor-service is unreachable");
        }
    }

    /** Copies the Authorization header of the request we are handling (if any, e.g. not in tests). */
    private void forwardToken(HttpHeaders headers) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest current = attrs.getRequest();
            String auth = current.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null) headers.set(HttpHeaders.AUTHORIZATION, auth);
        }
    }
}