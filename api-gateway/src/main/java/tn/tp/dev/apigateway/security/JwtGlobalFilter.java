package tn.tp.dev.apigateway.security;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tn.tp.dev.apigateway.service.JwtService;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Checks the JWT of every request going through the gateway (step 3).
 * WebFlux version of TP4's JwtAuthFilter: the gateway is reactive, so it is a GlobalFilter.
 */
@Component
@RequiredArgsConstructor
public class JwtGlobalFilter implements GlobalFilter, Ordered {

    private final JwtService jwtService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        HttpMethod method = request.getMethod();

        // 1. Public paths and CORS preflight: no token needed
        if (HttpMethod.OPTIONS.equals(method) || isPublic(path)) {
            return chain.filter(exchange);
        }

        // 2. Missing or badly formatted header -> 401
        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        // 3. Invalid signature or expired token -> 401
        Claims claims;
        try {
            claims = jwtService.validateToken(header.substring(7));
        } catch (Exception e) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }

        String role = jwtService.getRole(claims);
        String status = jwtService.getStatus(claims);

        // 4. Only an ACTIVE hospital can publish a need -> otherwise 403
        if (HttpMethod.POST.equals(method) && path.equals("/api/requests")
                && !("HOSPITAL".equals(role) && "ACTIVE".equals(status))) {
            return error(exchange, HttpStatus.FORBIDDEN, "Only an approved hospital can publish a need");
        }

        // 5. Hospital approval endpoints are for ADMIN only -> otherwise 403
        if (path.startsWith("/api/auth/hospitals") && !"ADMIN".equals(role)) {
            return error(exchange, HttpStatus.FORBIDDEN, "Admin only");
        }

        // 6. OK: continue to the service, with the Authorization header unchanged
        return chain.filter(exchange);
    }

    private boolean isPublic(String path) {
        return path.equals("/api/auth/login")
                || path.startsWith("/api/auth/register/")
                || path.equals("/api/alerts/stream/public");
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
                + "\"message\":\"" + escape(message) + "\","
                + "\"path\":\"" + escape(exchange.getRequest().getPath().value()) + "\""
                + "}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Runs before the gateway's routing filters. */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
