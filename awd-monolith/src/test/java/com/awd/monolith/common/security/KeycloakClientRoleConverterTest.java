package com.awd.monolith.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeycloakClientRoleConverterTest {

    private final KeycloakClientRoleConverter converter = new KeycloakClientRoleConverter("gateway");

    @Test
    void mapsOnlyRolesForConfiguredKeycloakClient() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of(
                        "gateway", Map.of("roles", List.of("user", "admin")),
                        "another-client", Map.of("roles", List.of("admin"))))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();

        assertEquals(
                List.of(new SimpleGrantedAuthority("ROLE_user"), new SimpleGrantedAuthority("ROLE_admin")),
                converter.convert(jwt));
    }

    @Test
    void ignoresMissingOrMalformedRoleClaims() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of("gateway", Map.of("roles", List.of(1, true))))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();

        assertEquals(List.of(), converter.convert(jwt));
    }
}
