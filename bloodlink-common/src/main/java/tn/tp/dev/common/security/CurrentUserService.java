package tn.tp.dev.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserService {

    public CurrentUser getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !(authentication.getPrincipal() instanceof CurrentUser)) {
            throw new IllegalStateException("No authenticated user found");
        }

        return (CurrentUser) authentication.getPrincipal();
    }
}