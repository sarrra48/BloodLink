package tn.tp.dev.requestservice.client;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

/**
 * Two RestClient builders:
 * - the normal one (@Primary): used by default everywhere, including by the Eureka client itself
 *   to reach http://localhost:8761. It must NOT be load-balanced, otherwise Eureka would look up
 *   "localhost" as a service name and fail at startup.
 * - the load-balanced one (@LoadBalanced): only RealDonorClient asks for it, so that
 *   "http://donor-service" is looked up in Eureka (section 13.4).
 */
@Configuration
public class RestClientConfig {

    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}
