package com.awd.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GatewayRoutesConfiguration {

    @Bean
    RouteLocator jobBoardRoutes(
            RouteLocatorBuilder builder,
            @Value("${awd.gateway.monolith-uri:lb://awd-monolith}") String monolithUri) {
        return builder.routes()
                .route("monolith-api", route -> route.path("/api/**")
                        .uri(monolithUri))
                .route("candidates-root", route -> route.path("/candidat")
                        .filters(filters -> filters.setPath("/api/candidates"))
                        .uri(monolithUri))
                .route("candidates", route -> route.path("/candidat/**")
                        .filters(filters -> filters.stripPrefix(1).prefixPath("/api/candidates"))
                        .uri(monolithUri))
                .route("jobs-root", route -> route.path("/jobs")
                        .filters(filters -> filters.setPath("/api/jobs"))
                        .uri(monolithUri))
                .route("jobs", route -> route.path("/jobs/**")
                        .filters(filters -> filters.stripPrefix(1).prefixPath("/api/jobs"))
                        .uri(monolithUri))
                .route("applications-root", route -> route.path("/candidature")
                        .filters(filters -> filters.setPath("/api/applications"))
                        .uri(monolithUri))
                .route("applications", route -> route.path("/candidature/**")
                        .filters(filters -> filters.stripPrefix(1).prefixPath("/api/applications"))
                        .uri(monolithUri))
                .route("addresses-root", route -> route.path("/addresses")
                        .filters(filters -> filters.setPath("/api/addresses"))
                        .uri(monolithUri))
                .route("addresses", route -> route.path("/addresses/**")
                        .filters(filters -> filters.stripPrefix(1).prefixPath("/api/addresses"))
                        .uri(monolithUri))
                .route("categories-root", route -> route.path("/categories")
                        .filters(filters -> filters.setPath("/api/categories"))
                        .uri(monolithUri))
                .route("categories", route -> route.path("/categories/**")
                        .filters(filters -> filters.stripPrefix(1).prefixPath("/api/categories"))
                        .uri(monolithUri))
                .route("docs-candidates", route -> route.path("/docs/candidat")
                        .filters(filters -> filters.setPath("/v3/api-docs/1-candidat"))
                        .uri(monolithUri))
                .route("docs-jobs", route -> route.path("/docs/job")
                        .filters(filters -> filters.setPath("/v3/api-docs/2-job"))
                        .uri(monolithUri))
                .route("docs-applications", route -> route.path("/docs/candidature")
                        .filters(filters -> filters.setPath("/v3/api-docs/3-candidature"))
                        .uri(monolithUri))
                .build();
    }
}
