package tn.tp.dev.common.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JwtConfig {

    @Bean
    public JwtTokenProvider jwtTokenProvider(@Value("${jwt.secret}") String secret) {
        return new JwtTokenProvider(secret);
    }

    // The JwtAuthenticationFilter is deliberately NOT a bean: a Filter bean is also registered by
    // Spring Boot as a servlet filter that runs before Spring Security and loses the authentication.
    // Each service's SecurityConfig does: new JwtAuthenticationFilter(jwtTokenProvider).
}
