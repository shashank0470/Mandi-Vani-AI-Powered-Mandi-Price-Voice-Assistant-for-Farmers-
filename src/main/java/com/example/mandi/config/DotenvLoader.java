package com.example.mandi.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Loads a {@code .env} file from the working directory into Spring's environment
 * as a property source, so {@code @Value("${DATA_GOV_API_KEY:}")} and similar
 * placeholders resolve even when the variables are not exported in the OS.
 *
 * Runs before the application context is refreshed, so all beans see the loaded
 * values. Explicit OS environment variables always take precedence.
 */
public class DotenvLoader implements EnvironmentPostProcessor, Ordered {

    private static final Logger log = LoggerFactory.getLogger(DotenvLoader.class);
    private static final String PROPERTY_SOURCE_NAME = "mandiDotenv";

    @Override
    public int getOrder() {
        return HIGHEST_PRECEDENCE;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> props = loadDotenv();
        if (props.isEmpty()) {
            return;
        }
        MapPropertySource source = new MapPropertySource(PROPERTY_SOURCE_NAME, props);
        environment.getPropertySources().addFirst(source);
        log.info("Loaded {} properties from .env file", props.size());
    }

    private Map<String, Object> loadDotenv() {
        Map<String, Object> props = new LinkedHashMap<>();
        try {
            Resource resource = new PathMatchingResourcePatternResolver()
                    .getResource("file:.env");
            if (!resource.exists()) {
                return props;
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    int eq = line.indexOf('=');
                    if (eq < 0) {
                        continue;
                    }
                    String key = line.substring(0, eq).trim();
                    String value = line.substring(eq + 1).trim();
                    // Strip surrounding quotes
                    if ((value.startsWith("\"") && value.endsWith("\""))
                            || (value.startsWith("'") && value.endsWith("'"))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    if (key.isEmpty()) {
                        continue;
                    }
                    // OS environment variables and -D system properties take precedence over .env
                    if (System.getenv(key) == null && System.getProperty(key) == null) {
                        props.put(key, value);
                    }
                }
            }
        } catch (IOException e) {
            log.warn("Failed to load .env file: {}", e.getMessage());
        }
        return props;
    }
}
