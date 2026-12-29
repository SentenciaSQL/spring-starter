package com.example.boilerplate.security.jwt;

import org.springframework.security.oauth2.jose.jws.JwsAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

record JwtKeys(JwsAlgorithm algorithm, NimbusJwtEncoder encoder, NimbusJwtDecoder decoder) {
}
