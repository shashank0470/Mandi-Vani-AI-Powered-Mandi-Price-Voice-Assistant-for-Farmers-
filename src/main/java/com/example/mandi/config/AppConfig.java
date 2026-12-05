package com.example.mandi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

/**
 * Central bean configuration for Mandi Vani.
 */
@Configuration
public class AppConfig {

    /**
     * RestClient for the Agmarknet (data.gov.in) API with configurable timeouts.
     */
    @Bean
    public RestClient agmarknetRestClient(
            @Value("${mandi.api.base-url}") String baseUrl,
            @Value("${mandi.api.connect-timeout-seconds:10}") int connectTimeout,
            @Value("${mandi.api.read-timeout-seconds:15}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout * 1000);
        factory.setReadTimeout(readTimeout * 1000);
        return RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .build();
    }

    /**
     * WebClient for AI/LLM provider calls.
     */
    @Bean
    public WebClient aiWebClient(
            @Value("${mandi.ai.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${mandi.ai.connect-timeout-seconds:8}") int connectTimeout,
            @Value("${mandi.ai.read-timeout-seconds:12}") int readTimeout) {
        return WebClient.builder()
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(
                        reactor.netty.http.client.HttpClient.create()
                                .responseTimeout(Duration.ofSeconds(readTimeout))
                ))
                .build();
    }
}
