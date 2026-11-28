package com.omnistock.api_gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.Arrays;
import java.util.List;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.setPath;
import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

@Configuration
public class GatewayConfig {

    @Bean
    public RouterFunction<ServerResponse> authRoute() {
        return route("auth-service")
                .route(path("/api/auth/**"), http())
                .filter(lb("AUTH-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> authDirectRoute() {
        return route("auth-service-direct")
                .route(path("/auth/**"), http())
                .filter(lb("AUTH-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> adminRoute() {
        return route("admin-service")
                .route(path("/api/admin/**"), http())
                .filter(lb("AUTH-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> productRoute() {
        return route("product-service")
                .route(path("/api/products/**"), http())
                .filter(lb("PRODUCT-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> inventoryRoute() {
        return route("inventory-service")
                .route(path("/api/inventory/**"), http())
                .filter(lb("INVENTORY-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> orderRoute() {
        return route("order-service")
                .route(path("/api/orders/**"), http())
                .filter(lb("ORDER-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> authApiDocsRoute() {
        return route("auth-api-docs")
                .route(path("/v3/api-docs/auth-service"), http())
                .before(setPath("/v3/api-docs"))
                .filter(lb("AUTH-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> productApiDocsRoute() {
        return route("product-api-docs")
                .route(path("/v3/api-docs/product-service"), http())
                .before(setPath("/v3/api-docs"))
                .filter(lb("PRODUCT-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> inventoryApiDocsRoute() {
        return route("inventory-api-docs")
                .route(path("/v3/api-docs/inventory-service"), http())
                .before(setPath("/v3/api-docs"))
                .filter(lb("INVENTORY-SERVICE"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> orderApiDocsRoute() {
        return route("order-api-docs")
                .route(path("/v3/api-docs/order-service"), http())
                .before(setPath("/v3/api-docs"))
                .filter(lb("ORDER-SERVICE"))
                .build();
    }

    @Value("${cors.allowed-origins:https://www.srithanpenugonda.in,https://srithanpenugonda.in,http://localhost:5173,http://127.0.0.1:5173,http://localhost:4173,http://127.0.0.1:4173}")
    private String corsAllowedOrigins;

    @Bean
    public FilterRegistrationBean<CorsFilter> corsFilterRegistration() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);

        List<String> exactOrigins = Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty() && !s.contains("*"))
                .toList();
        config.setAllowedOrigins(exactOrigins);

        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setMaxAge(3600L);
        source.registerCorsConfiguration("/**", config);

        FilterRegistrationBean<CorsFilter> bean = new FilterRegistrationBean<>(new CorsFilter(source));
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return bean;
    }
}
