package tn.tp.dev.requestservice.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** TP4's JwtAuthFilter, with the 2 changes of step 5. */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    // Change (1): no shouldNotFilter() -> the filter runs on every path.

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        // Change (2): no token -> continue unauthenticated; SecurityConfig decides (401 if protected)
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        Claims claims;
        try {
            claims = jwtService.validateToken(header.substring(7));
        } catch (Exception e) {
            // Invalid or expired token -> 401 with the 13.2 body
            ErrorJson.write(response, 401, "Unauthorized", "Invalid or expired token", request.getRequestURI());
            return;
        }

        // Authenticated user: name = user id (sub), authority = ROLE_<role>; all claims kept as details
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                claims.getSubject(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + claims.get("role", String.class))));
        authentication.setDetails(claims);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        filterChain.doFilter(request, response);
    }
}