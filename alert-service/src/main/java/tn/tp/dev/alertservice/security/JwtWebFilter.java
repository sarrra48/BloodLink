package tn.tp.dev.alertservice.security;

import io.jsonwebtoken.Claims;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * WebFlux version of TP4's JwtAuthFilter (same idea as the gateway's GlobalFilter).
 * If the token is OK, the user id and role are stored on the request: exchange.getAttribute("userId").
 */
@Component
public class JwtWebFilter implements WebFilter {

    private final JwtService jwtService;

    public JwtWebFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        // the public board needs no token
        if (path.equals("/api/alerts/stream/public")) {
            return chain.filter(exchange);
        }

        String header = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        Claims claims;
        try {
            claims = jwtService.validateToken(header.substring(7));
        } catch (Exception e) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
        String role = claims.get("role", String.class);

        if (path.startsWith("/api/alerts/stream/donor") && !role.equals("DONOR")) {
            return error(exchange, HttpStatus.FORBIDDEN, "Only donors can open the donor stream");
        }
        if (path.startsWith("/api/alerts/stream/hospital") && !role.equals("HOSPITAL") && !role.equals("ADMIN")) {
            return error(exchange, HttpStatus.FORBIDDEN, "Only hospitals can open a hospital stream");
        }

        exchange.getAttributes().put("userId", Long.valueOf(claims.getSubject()));
        exchange.getAttributes().put("role", role);
        return chain.filter(exchange);
    }

    /** JSON error body of section 13.2. */
    private Mono<Void> error(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"timestamp\":\"" + Instant.now() + "\",\"status\":" + status.value()
                + ",\"error\":\"" + status.getReasonPhrase() + "\",\"message\":\"" + message
                + "\",\"path\":\"" + exchange.getRequest().getPath().value() + "\"}";
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body.getBytes())));
    }
}
