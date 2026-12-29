package com.example.boilerplate.authorization.service;

import java.util.UUID;

/** Resolves the effective roles and permissions of a user. Replace to add caching or another source. */
public interface AuthorityResolver {

    UserAuthorities resolve(UUID userId);
}
