package com.example.boilerplate.authorization.service;

import com.example.boilerplate.authorization.repository.AuthorizationRepository;
import com.example.boilerplate.config.properties.AuthorizationProperties;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DatabaseAuthorityResolver implements AuthorityResolver {

    private final AuthorizationRepository repository;
    private final AuthorizationProperties properties;

    @Override
    @Transactional(readOnly = true)
    public UserAuthorities resolve(UUID userId) {
        Set<String> roles = repository.findEnabledRoleCodes(userId);
        if (roles.contains(properties.superAdminRole())) {
            return new UserAuthorities(roles, repository.findAllPermissionCodes(), true);
        }
        Set<String> permissions = roles.isEmpty() ? Set.of() : repository.findGrantedPermissionCodes(userId);
        return new UserAuthorities(roles, permissions, false);
    }
}
