package tn.tp.dev.alertservice.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/** Runs JwtWebFilter on fake requests (no server, no Kafka needed). */
class JwtWebFilterTest {

    private static final String SECRET = "bloodlink-dev-secret-key-change-me-2026-0123456789";
    private final JwtWebFilter filter = new JwtWebFilter(new JwtService(SECRET));

    private static String token(long id, String role) {
        Date now = new Date();
        return Jwts.builder().subject(String.valueOf(id)).claim("role", role).claim("status", "ACTIVE")
                .issuedAt(now).expiration(new Date(now.getTime() + 3_600_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();
    }

    private record Result(MockServerWebExchange exchange, boolean passed) {
        HttpStatus status() { return (HttpStatus) exchange.getResponse().getStatusCode(); }
    }

    private Result run(String path, String token) {
        MockServerHttpRequest.BaseBuilder<?> b = MockServerHttpRequest.get(path);
        if (token != null) b.header("Authorization", "Bearer " + token);
        MockServerWebExchange exchange = MockServerWebExchange.from(b.build());
        AtomicBoolean passed = new AtomicBoolean(false);
        WebFilterChain chain = ex -> { passed.set(true); return Mono.empty(); };
        filter.filter(exchange, chain).block();
        return new Result(exchange, passed.get());
    }

    @Test
    void publicStreamNeedsNoToken() {
        assertTrue(run("/api/alerts/stream/public", null).passed());
    }

    @Test
    void noTokenGives401() {
        Result r = run("/api/alerts/stream/donor", null);
        assertFalse(r.passed());
        assertEquals(HttpStatus.UNAUTHORIZED, r.status());
    }

    @Test
    void badTokenGives401() {
        assertEquals(HttpStatus.UNAUTHORIZED, run("/api/alerts/stream/donor", "abc").status());
    }

    @Test
    void expiredTokenGives401() {
        String expired = Jwts.builder().subject("4").claim("role", "DONOR")
                .issuedAt(new Date(System.currentTimeMillis() - 7_200_000))
                .expiration(new Date(System.currentTimeMillis() - 3_600_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();
        assertEquals(HttpStatus.UNAUTHORIZED, run("/api/alerts/stream/donor", expired).status());
    }

    @Test
    void donorStreamPassesForDonorAndStoresUser() {
        Result r = run("/api/alerts/stream/donor", token(4, "DONOR"));
        assertTrue(r.passed());
        assertEquals(4L, AuthAttributes.userId(r.exchange()));
        assertEquals("DONOR", AuthAttributes.role(r.exchange()));
    }

    @Test
    void donorStreamRefusesHospital() {
        assertEquals(HttpStatus.FORBIDDEN, run("/api/alerts/stream/donor", token(2, "HOSPITAL")).status());
    }

    @Test
    void hospitalStreamPassesForHospitalAndAdmin() {
        assertTrue(run("/api/alerts/stream/hospital/1", token(2, "HOSPITAL")).passed());
        assertTrue(run("/api/alerts/stream/hospital/1", token(1, "ADMIN")).passed());
    }

    @Test
    void hospitalStreamRefusesDonor() {
        assertEquals(HttpStatus.FORBIDDEN, run("/api/alerts/stream/hospital/1", token(4, "DONOR")).status());
    }
}