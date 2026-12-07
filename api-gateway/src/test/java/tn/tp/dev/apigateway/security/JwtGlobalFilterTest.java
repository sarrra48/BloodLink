package tn.tp.dev.apigateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import tn.tp.dev.apigateway.service.JwtService;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class JwtGlobalFilterTest {

    private static final String SECRET = "bloodlink-dev-secret-key-change-me-2026-0123456789";
    private final JwtService jwt = new JwtService(SECRET);
    private final JwtGlobalFilter filter = new JwtGlobalFilter(jwt);

    // Accounts of section 13.8
    private final String chu = jwt.generateToken(2, "chu.tunis@bloodlink.tn", "HOSPITAL", "ACTIVE", "CHU Tunis");
    private final String clinique = jwt.generateToken(3, "clinique.sfax@bloodlink.tn", "HOSPITAL", "PENDING", "Clinique Sfax");
    private final String sami = jwt.generateToken(4, "donor1@bloodlink.tn", "DONOR", "ACTIVE", "Sami");
    private final String admin = jwt.generateToken(1, "admin@bloodlink.tn", "ADMIN", "ACTIVE", "Admin");

    /** Runs the filter; returns the exchange and whether the request was passed on. */
    private Result run(MockServerHttpRequest request) {
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean passed = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> { passed.set(true); return reactor.core.publisher.Mono.empty(); };
        filter.filter(exchange, chain).block();
        return new Result(exchange, passed.get());
    }

    private record Result(MockServerWebExchange exchange, boolean passed) {
        HttpStatus status() { return (HttpStatus) exchange.getResponse().getStatusCode(); }
        String body() { return exchange.getResponse().getBodyAsString().block(); }
    }

    private static String bearer(String token) { return "Bearer " + token; }

    @Test
    void publicPathsPassWithoutToken() {
        assertTrue(run(MockServerHttpRequest.post("/api/auth/login").build()).passed());
        assertTrue(run(MockServerHttpRequest.post("/api/auth/register/donor").build()).passed());
        assertTrue(run(MockServerHttpRequest.get("/api/alerts/stream/public").build()).passed());
        assertTrue(run(MockServerHttpRequest.options("/api/requests").build()).passed());
    }

    @Test
    void missingTokenGives401WithJsonBody() {
        Result r = run(MockServerHttpRequest.get("/api/requests").build());
        assertFalse(r.passed());
        assertEquals(HttpStatus.UNAUTHORIZED, r.status());
        String body = r.body();
        assertTrue(body.contains("\"status\":401"), body);
        assertTrue(body.contains("\"path\":\"/api/requests\""), body);
    }

    @Test
    void badSignatureGives401() {
        String other = new JwtService("another-secret-that-is-long-enough-for-hs256-0123").generateToken(2, "x", "HOSPITAL", "ACTIVE", "X");
        Result r = run(MockServerHttpRequest.get("/api/requests").header("Authorization", bearer(other)).build());
        assertEquals(HttpStatus.UNAUTHORIZED, r.status());
    }

    @Test
    void expiredTokenGives401() {
        String expired = Jwts.builder()
                .subject("2").claim("role", "HOSPITAL").claim("status", "ACTIVE")
                .issuedAt(new Date(System.currentTimeMillis() - 7_200_000))
                .expiration(new Date(System.currentTimeMillis() - 3_600_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();
        Result r = run(MockServerHttpRequest.get("/api/requests").header("Authorization", bearer(expired)).build());
        assertEquals(HttpStatus.UNAUTHORIZED, r.status());
    }

    @Test
    void donorCannotPublishANeed() {
        Result r = run(MockServerHttpRequest.post("/api/requests").header("Authorization", bearer(sami)).build());
        assertFalse(r.passed());
        assertEquals(HttpStatus.FORBIDDEN, r.status());
    }

    @Test
    void pendingHospitalCannotPublishANeed() {
        Result r = run(MockServerHttpRequest.post("/api/requests").header("Authorization", bearer(clinique)).build());
        assertEquals(HttpStatus.FORBIDDEN, r.status());
    }

    @Test
    void activeHospitalCanPublishANeed() {
        assertTrue(run(MockServerHttpRequest.post("/api/requests").header("Authorization", bearer(chu)).build()).passed());
    }

    @Test
    void donorCanPledge() {
        // only the exact POST /api/requests is restricted to hospitals
        assertTrue(run(MockServerHttpRequest.post("/api/requests/1/pledges").header("Authorization", bearer(sami)).build()).passed());
    }

    @Test
    void hospitalApprovalIsAdminOnly() {
        assertEquals(HttpStatus.FORBIDDEN,
                run(MockServerHttpRequest.get("/api/auth/hospitals").header("Authorization", bearer(chu)).build()).status());
        assertTrue(run(MockServerHttpRequest.get("/api/auth/hospitals").header("Authorization", bearer(admin)).build()).passed());
    }
}
