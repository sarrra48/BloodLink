package tn.tp.dev.requestservice.security;

import io.jsonwebtoken.Claims;
import org.springframework.security.core.context.SecurityContextHolder;

/** Who is calling? Reads the claims put there by JwtAuthFilter. */
public class CurrentUser {

    private static Claims claims() {
        return (Claims) SecurityContextHolder.getContext().getAuthentication().getDetails();
    }

    public static Long id()       { return Long.valueOf(claims().getSubject()); }
    public static String email()  { return claims().get("email", String.class); }
    public static String role()   { return claims().get("role", String.class); }
    public static String status() { return claims().get("status", String.class); }
    public static String name()   { return claims().get("name", String.class); }
}
