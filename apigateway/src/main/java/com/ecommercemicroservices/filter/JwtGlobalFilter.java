package com.ecommercemicroservices.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Component
public class JwtGlobalFilter implements GlobalFilter {

    @Value("${jwt.secret}")
    private String secret;

    private final List<String> publicPaths = List.of("/auth/register", "/auth/login", "/payments/webhook");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // PUBLIC – skip
        if (publicPaths.stream().anyMatch(path::equals)) {
            return chain.filter(exchange);
        }

        List<String> authHeaders = request.getHeaders().get("Authorization");
        if (authHeaders == null || authHeaders.isEmpty() || !authHeaders.get(0).startsWith("Bearer ")) {
            return onError(exchange, "Missing token", HttpStatus.UNAUTHORIZED);
        }

        try {
            String token = authHeaders.get(0).substring(7);
            Claims claims = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))  // Use verifyWith for HS256
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            // Add user info to request
            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("user-id", claims.getSubject())
                    .header("user-role", claims.get("role", String.class))
                    .build();

            ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();

            // Admin check for products
            if (path.startsWith("/products") && !"ADMIN".equals(claims.get("role"))) {
                return onError(mutatedExchange, "Admin only", HttpStatus.FORBIDDEN);
            }

            return chain.filter(mutatedExchange);
        } catch (Exception e) {
            return onError(exchange, "Invalid token", HttpStatus.UNAUTHORIZED);
        }
    }

    private Mono<Void> onError(ServerWebExchange exchange, String message, HttpStatus status) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().add("Content-Type", "application/json");
        return response.writeWith(Mono.just(response.bufferFactory().wrap(("{\"error\":\"" + message + Arrays.toString("\"}".getBytes())).getBytes())));
    }
}