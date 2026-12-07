package tn.tp.dev.alertservice;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import tn.tp.dev.alertservice.security.JwtService;
import tn.tp.dev.alertservice.security.JwtWebFilter;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

/** The security rules of step 12, on fake requests. */
class JwtWebFilterTest {

    private static final String SECRET = "bloodlink-dev-secret-key-change-me-2026-0123456789";
    private final JwtWebFilter filter = new JwtWebFilter(new JwtService(SECRET));

    private static String token(long id, String role) {
        return Jwts.builder().subject(String.valueOf(id)).claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();
    }

    /** Returns the HTTP status, or 200 if the request was let through. */
    private int run(String path, String token, MockServerWebExchange[] keep) {
        var request = MockServerHttpRequest.get(path);
        if (token != null) request.header("Authorization", "Bearer " + token);
        MockServerWebExchange exchange = MockServerWebExchange.from(request.build());
        if (keep != null) keep[0] = exchange;
        boolean[] passed = {false};
        filter.filter(exchange, ex -> { passed[0] = true; return Mono.empty(); }).block();
        return passed[0] ? 200 : exchange.getResponse().getStatusCode().value();
    }

    @Test
    void securityRules() {
        assertEquals(200, run("/api/alerts/stream/public", null, null));
        assertEquals(401, run("/api/alerts/stream/donor", null, null));
        assertEquals(401, run("/api/alerts/stream/donor", "abc", null));
        assertEquals(403, run("/api/alerts/stream/donor", token(2, "HOSPITAL"), null));
        assertEquals(403, run("/api/alerts/stream/hospital/1", token(4, "DONOR"), null));
        assertEquals(200, run("/api/alerts/stream/hospital/1", token(1, "ADMIN"), null));
    }

    @Test
    void theUserIsStoredOnTheRequest() {
        MockServerWebExchange[] keep = new MockServerWebExchange[1];
        assertEquals(200, run("/api/alerts/stream/donor", token(4, "DONOR"), keep));
        assertEquals(4L, (Long) keep[0].getAttribute("userId"));
        assertEquals("DONOR", keep[0].getAttribute("role"));
    }
}
