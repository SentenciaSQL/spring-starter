package com.example.boilerplate.security.jwt;

import com.example.boilerplate.authorization.service.AuthorityResolver;
import com.example.boilerplate.authorization.service.UserAuthorities;
import com.example.boilerplate.config.properties.AuthorizationProperties;
import com.example.boilerplate.security.context.AuthenticatedUser;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatabaseJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final SessionValidator sessionValidator;
    private final AuthorityResolver authorityResolver;
    private final AuthorizationProperties properties;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UUID userId = parse(jwt.getSubject());
        UUID sessionId = parse(jwt.getClaimAsString(JwtAccessTokenIssuer.SESSION_CLAIM));
        String email = sessionValidator.findActiveSessionOwner(userId, sessionId)
                .orElseThrow(() -> new InvalidBearerTokenException("Session is no longer active"));
        UserAuthorities resolved = authorityResolver.resolve(userId);

        List<GrantedAuthority> authorities = new ArrayList<>();
        resolved.permissions().forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));
        resolved.roles().forEach(code -> authorities.add(new SimpleGrantedAuthority(properties.rolePrefix() + code)));

        AuthenticatedUser principal = new AuthenticatedUser(
                userId, sessionId, email, resolved.roles(), resolved.permissions(), resolved.superAdmin());
        return new JwtAuthenticationToken(jwt, principal, authorities);
    }

    private static UUID parse(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidBearerTokenException("Malformed token claims");
        }
    }
}
