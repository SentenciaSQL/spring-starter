package com.example.boilerplate.authorization.service;

import java.util.Set;

public record UserAuthorities(Set<String> roles, Set<String> permissions, boolean superAdmin) {

    public UserAuthorities {
        roles = Set.copyOf(roles);
        permissions = Set.copyOf(permissions);
    }
}
