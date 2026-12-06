package tn.tp.dev.alertservice.security;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Step 12: the WebFlux version of a servlet filter (like the gateway's GlobalFilter).
 * Checks the JWT on every request to alert-service, then stores the user in the exchange attributes.
 */
@Component
@RequiredArgsConstructor
public class JwtWebFilter implements WebFilter {

    private final JwtService jwtService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        // 1. Public board and CORS preflight: no token needed
        if (HttpMethod.OPTIONS.equals(request.getMethod()) || path.equals("/api/alerts/stream/public")) {
            return chain.filter(exchange);
        }

        // 2. Missing / bad header -> 401
        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        // 3. Invalid signature / expired -> 401
        Claims claims;
        try {
            claims = jwtService.validateToken(header.substring(7));
        } catch (Exception e) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
        String role = claims.get("role", String.class);

        // 4. Role rules of section 5.2 for the streams -> 403
        if (path.startsWith("/api/alerts/stream/donor") && !"DONOR".equals(role)) {
            return error(exchange, HttpStatus.FORBIDDEN, "Only donors can open the donor stream");
        }
        if (path.startsWith("/api/alerts/stream/hospital") && !("HOSPITAL".equals(role) || "ADMIN".equals(role))) {
            return error(exchange, HttpStatus.FORBIDDEN, "Only hospitals can open a hospital stream");
        }

        // 5. OK: remember who is calling, for the controllers (step 14)
        exchange.getAttributes().put(AuthAttributes.USER_ID, Long.valueOf(claims.getSubject()));
        exchange.getAttributes().put(AuthAttributes.ROLE, role);
        return chain.filter(exchange);
    }

    /** Writes the error body of section 13.2: timestamp, status, error, message, path. */
    private Mono<Void> error(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{"
                + "\"timestamp\":\"" + Instant.now() + "\","
                + "\"status\":" + status.value() + ","
                + "\"error\":\"" + status.getReasonPhrase() + "\","
                + "\"message\":\"" + message + "\","
                + "\"path\":\"" + exchange.getRequest().getPath().value().replace("\"", "\\\"") + "\""
                + "}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }
}