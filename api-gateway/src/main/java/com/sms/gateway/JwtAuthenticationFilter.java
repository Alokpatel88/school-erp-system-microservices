package com.sms.gateway;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements GlobalFilter {

    private final JwtUtil jwtUtil;

    // ── Public endpoints — JWT NOT required ──────────────────────────────
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/login",
            // register is NOT public — requires SCHOOL_ADMIN token
            "/api/auth/refresh-token",
            "/api/auth/forgot-password",
            "/api/auth/reset-password",
            "/api/auth/verify-email",
            "/api/auth/validate-token",
            "/api/school/code/",          // public school branding
            "/api/notice/school/",        // public notices
            "/swagger-ui",
            "/v3/api-docs",
            "/auth-service/v3/api-docs",
            "/student-service/v3/api-docs",
            "/fee-service/v3/api-docs",
            "/school-service/v3/api-docs",
            "/actuator/health",
            "/actuator/info",
            "/fallback/"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Skip JWT for public paths
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        // Allow pre-flight CORS
        if ("OPTIONS".equalsIgnoreCase(request.getMethod().name())) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return onError(exchange, "Missing or invalid Authorization header", HttpStatus.UNAUTHORIZED);
        }

        String token = authHeader.substring(7);
        if (!jwtUtil.isTokenValid(token)) {
            return onError(exchange, "Invalid or expired JWT token", HttpStatus.UNAUTHORIZED);
        }

        try {
            Claims claims = jwtUtil.extractAllClaims(token);
            String username   = claims.getSubject();
            String role       = claims.get("role", String.class);
            Object schoolIdObj = claims.get("schoolId");
            Object userIdObj   = claims.get("userId");

            log.debug("Gateway auth: user={} role={} path={}", username, role, path);

            // Forward enriched headers to downstream services
            ServerHttpRequest mutated = request.mutate()
                    .header("X-Auth-User",   username)
                    .header("X-Auth-Role",   role != null ? role : "")
                    .header("X-Auth-Token",  token)
                    .header("X-User-Id",     userIdObj != null ? userIdObj.toString() : "")
                    .header("X-School-Id",   schoolIdObj != null ? schoolIdObj.toString() : "")
                    .header("X-School-Code", safeStr(claims.get("schoolCode")))
                    .build();

            return chain.filter(exchange.mutate().request(mutated).build());

        } catch (Exception e) {
            log.error("Gateway JWT processing error: {}", e.getMessage());
            return onError(exchange, "Token processing error", HttpStatus.UNAUTHORIZED);
        }
    }

    private boolean isPublicPath(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::startsWith);
    }

    private String safeStr(Object o) {
        return o != null ? o.toString() : "";
    }

    private Mono<Void> onError(ServerWebExchange exchange, String message, HttpStatus status) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = String.format(
                "{\"success\":false,\"message\":\"%s\",\"errorCode\":\"%s\",\"timestamp\":\"%s\"}",
                message, status.name(), java.time.LocalDateTime.now()
        );
        var buffer = response.bufferFactory().wrap(body.getBytes());
        return response.writeWith(Mono.just(buffer));
    }
}
