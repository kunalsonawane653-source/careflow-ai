package com.careflow.security;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(1) // Run before JWT authentication filter
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;

    public RateLimitFilter(RateLimiterRegistry registry) {
        this.rateLimiter = registry.rateLimiter("auth-api");
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();

        // Apply rate limiting to all auth endpoints (POST, PUT, GET for token operations)
        if (path.startsWith("/api/v1/auth/") && isAuthEndpoint(request.getMethod())) {
            if (!rateLimiter.acquirePermission()) {
                response.setStatus(429); // SC_TOO_MANY_REQUESTS
                response.setHeader("Retry-After", "60"); // 1 minute = limit refresh period
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":{\"code\":\"rate_limit_exceeded\",\"message\":\"Too many requests. Please try again later.\"}}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAuthEndpoint(String method) {
        return "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "GET".equalsIgnoreCase(method);
    }
}