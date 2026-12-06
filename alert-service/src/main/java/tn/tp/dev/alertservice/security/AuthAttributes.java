package tn.tp.dev.alertservice.security;

import org.springframework.web.server.ServerWebExchange;

/**
 * Names of the request attributes where JwtWebFilter stores the logged-in user,
 * and small helpers for the controllers (step 14) to read them back.
 * WebFlux has no SecurityContextHolder like request-service, so we use exchange attributes.
 */
public final class AuthAttributes {
    private AuthAttributes() {}

    public static final String USER_ID = "auth.userId";
    public static final String ROLE = "auth.role";

    public static Long userId(ServerWebExchange exchange) {
        return exchange.getAttribute(USER_ID);
    }

    public static String role(ServerWebExchange exchange) {
        return exchange.getAttribute(ROLE);
    }
}