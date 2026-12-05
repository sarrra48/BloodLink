package tn.tp.dev.apigateway.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private final SecretKey secretKey;

    // Reads jwt.secret from application.yml (JWT_SECRET env variable or the dev value)
    public JwtService(@Value("${jwt.secret}") String secret) {
        // Section 13.3: key = UTF-8 bytes of the secret (NOT Base64 like TP4)
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // Same as TP4: checks signature + expiry, throws an exception if invalid
    public Claims validateToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // The 3 readers asked by step 3
    public String getUserId(Claims claims) { return claims.getSubject(); }          // "sub"
    public String getRole(Claims claims)   { return claims.get("role", String.class); }
    public String getStatus(Claims claims) { return claims.get("status", String.class); }

    // For your test tokens (step 3, 2nd bullet): creates a token like B's auth-service will
    public String generateToken(long userId, String email, String role, String status, String name) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claims(Map.of("email", email, "role", role, "status", status, "name", name))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 3600_000L)) // 1 hour
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }
}