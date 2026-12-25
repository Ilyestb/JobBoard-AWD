package com.awd.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            ReactiveJwtAuthenticationConverter jwtAuthenticationConverter) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**", "/actuator/health", "/actuator/info",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/docs/**")
                        .permitAll()
                        .pathMatchers(HttpMethod.GET, "/candidat", "/candidat/**",
                                "/api/candidates", "/api/candidates/**",
                                "/addresses", "/addresses/**", "/api/addresses", "/api/addresses/**")
                        .hasAnyRole("user", "admin")
                        .pathMatchers("/candidat", "/candidat/**", "/api/candidates", "/api/candidates/**",
                                "/addresses", "/addresses/**", "/api/addresses", "/api/addresses/**")
                        .hasRole("admin")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .build();
    }

    @Bean
    ReactiveJwtAuthenticationConverter jwtAuthenticationConverter(
            @Value("${awd.security.keycloak.client-id:gateway}") String clientId) {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        KeycloakClientRoleConverter roleConverter = new KeycloakClientRoleConverter(clientId);
        converter.setJwtGrantedAuthoritiesConverter(jwt -> Flux.fromIterable(roleConverter.convert(jwt)));
        return converter;
    }
}
