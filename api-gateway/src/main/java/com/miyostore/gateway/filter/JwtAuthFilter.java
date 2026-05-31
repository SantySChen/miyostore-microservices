package com.miyostore.gateway.filter;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Key;
import java.util.List;

/**
 * JWT validation filter applied per-route in application.yml.
 * Validates token and injects X-User-Id and X-User-Email headers
 * so downstream services know who the user is.
 */
@Slf4j
@Component
public class JwtAuthFilter extends AbstractGatewayFilterFactory<JwtAuthFilter.Config> {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    public JwtAuthFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String path = exchange.getRequest().getPath().value();

            // Skip public paths
            if (isPublicPath(path)) {
                return chain.filter(exchange);
            }

            String authHeader = exchange.getRequest()
                    .getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

            if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                return unauthorized(exchange);
            }

            String token = authHeader.substring(7);

            try {
                Claims claims = Jwts.parserBuilder()
                        .setSigningKey(getSigningKey())
                        .build()
                        .parseClaimsJws(token)
                        .getBody();

                String email = claims.getSubject();
                String userId = claims.get("userId", String.class);

                // userId is mandatory — reject token if absent
                if (!StringUtils.hasText(userId)) {
                    log.warn("JWT token missing userId claim for subject: {}", email);
                    return unauthorized(exchange);
                }

                // Extract roles list e.g. ["ROLE_ADMIN"]
                @SuppressWarnings("unchecked")
                List<String> roles = claims.get("roles", List.class);
                String rolesHeader = (roles != null) ? String.join(",", roles) : "";

                // Inject user info headers for downstream services
                ServerWebExchange mutated = exchange.mutate()
                        .request(r -> r
                                .header("X-User-Email", email != null ? email : "")
                                .header("X-User-Id", userId)
                                .header("X-User-Roles", rolesHeader))
                        .build();

                return chain.filter(mutated);

            } catch (JwtException e) {
                log.warn("Invalid JWT token: {}", e.getMessage());
                return unauthorized(exchange);
            }
        };
    }

    private boolean isPublicPath(String path) {
        return path.startsWith("/api/auth/");
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }

    public static class Config {
        private List<String> excludePaths;
        public List<String> getExcludePaths() { return excludePaths; }
        public void setExcludePaths(List<String> v) { this.excludePaths = v; }
    }
}