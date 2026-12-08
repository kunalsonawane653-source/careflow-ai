package com.careflow.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.List;

@Configuration
public class StartupValidationConfig {

    private final Environment environment;

    public StartupValidationConfig(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void validateRequiredSecrets() {
        List<String> missing = List.of(
                "JWT_SECRET",
                "DB_USERNAME",
                "DB_PASSWORD"
        ).stream()
                .filter(key -> environment.getProperty(key) == null || environment.getProperty(key).isBlank())
                .toList();

        if (!missing.isEmpty()) {
            throw new IllegalStateException("Missing required environment variables: " + String.join(", ", missing));
        }

        // Validate JWT secret strength
        String jwtSecret = environment.getProperty("JWT_SECRET");
        if (jwtSecret != null && jwtSecret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters for HS512 (current: " + jwtSecret.length() + ")");
        }
    }
}
