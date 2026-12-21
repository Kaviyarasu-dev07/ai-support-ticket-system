package com.ticketsystem.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Configures the HTTP client used to call external AI APIs with safe timeouts.
 */
@Configuration
public class AiConfig {

    @Bean
    public RestClient aiRestClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        // Fail fast instead of hanging server threads if the AI provider is slow/down
        requestFactory.setConnectTimeout(5000);  // 5 seconds
        requestFactory.setReadTimeout(15000);    // 15 seconds

        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }
}
