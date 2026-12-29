package com.example.boilerplate.security.context;

import com.example.boilerplate.exception.UnauthorizedException;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider {

    public Optional<AuthenticatedUser> find() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user
                ? Optional.of(user)
                : Optional.empty();
    }

    public AuthenticatedUser require() {
        return find().orElseThrow(() -> new UnauthorizedException("UNAUTHORIZED", "Authentication is required"));
    }
}
