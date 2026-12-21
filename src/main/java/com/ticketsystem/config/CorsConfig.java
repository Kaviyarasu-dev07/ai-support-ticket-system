package com.ticketsystem.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configures CORS so the React frontend (http://localhost:5173)
 * can call our Spring Boot REST API with the Authorization header.
 */
@Configuration
public class CorsConfig {

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // Allow only the Vite React dev server origin
        config.setAllowedOrigins(List.of("http://localhost:5173"));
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
