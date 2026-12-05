package com.example.mandi.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;

import java.net.ServerSocket;
import java.util.Collections;

/**
 * Automatically selects a free TCP port if the default port (5000) is already
 * in use.
 *
 * Runs during application startup, before Spring Boot reads {@code server.port},
 * so the fallback port is applied cleanly.
 *
 * Behaviour:
 *   - Default: tries port 5000; if busy, tries 5001, 5002, ... up to 5010.
 *   - Override: set env var {@code PORT=8080} to force a specific port.
 */
public class SmartPortInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger log = LoggerFactory.getLogger(SmartPortInitializer.class);

    private static final int DEFAULT_PORT = 5000;
    private static final int MAX_ATTEMPTS = 10;

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        ConfigurableEnvironment env = applicationContext.getEnvironment();

        // If user explicitly set PORT env var, respect it and skip auto-fallback.
        String explicitPort = System.getenv("PORT");
        if (explicitPort == null || explicitPort.isBlank()) {
            explicitPort = System.getProperty("PORT");
        }

        int chosenPort;
        if (explicitPort != null && !explicitPort.isBlank()) {
            chosenPort = Integer.parseInt(explicitPort.trim());
            log.info("Using explicitly configured port: {}", chosenPort);
        } else {
            chosenPort = findFreePort(DEFAULT_PORT);
            if (chosenPort != DEFAULT_PORT) {
                log.warn("Port {} is already in use. Falling back to port {}.", DEFAULT_PORT, chosenPort);
            } else {
                log.info("Server will start on port {}.", chosenPort);
            }
        }

        // Override the environment property so Spring Boot / Tomcat uses it.
        MutablePropertySources sources = env.getPropertySources();
        sources.addFirst(
                new MapPropertySource(
                        "smartPort",
                        Collections.singletonMap("server.port", String.valueOf(chosenPort))
                )
        );
    }

    private int findFreePort(int startPort) {
        for (int port = startPort; port < startPort + MAX_ATTEMPTS; port++) {
            if (isPortFree(port)) {
                return port;
            }
        }
        // All attempted ports busy — let the OS assign a random free port (0).
        log.warn("Ports {}-{} are all in use. Letting OS assign a random port.", startPort, startPort + MAX_ATTEMPTS - 1);
        return 0;
    }

    private boolean isPortFree(int port) {
        try (ServerSocket socket = new ServerSocket()) {
            socket.setReuseAddress(true);
            socket.bind(new java.net.InetSocketAddress(port), 1);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
