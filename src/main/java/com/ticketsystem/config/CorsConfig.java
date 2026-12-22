package com.ticketsystem.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configures CORS so allowed React frontend origins (local or deployed)
 * can call our Spring Boot REST API with the Authorization header.
 */
@Configuration
public class CorsConfig {

    // Reads comma-separated origins from application.properties -> CORS_ALLOWED_ORIGINS env var
    @Value("${cors.allowed-origins:http://localhost:5173}")
    private String allowedOriginsProperty;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Split by comma, trim spaces, and ignore any empty values
        List<String> origins = Arrays.stream(allowedOriginsProperty.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();

        config.setAllowedOrigins(origins);
        // Allow all HTTP methods used by our API (OPTIONS is needed for preflight checks)
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        // Allow Authorization (JWT Bearer token) and Content-Type (JSON) headers
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        // Cache preflight response in browser for 1 hour
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
