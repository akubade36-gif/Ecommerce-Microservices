package com.ecommercemicroservices.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Value("${jwt.secret}")
    private String secret;

    // Exact public endpoints (no wildcards)
    private final Set<String> PUBLIC_ENDPOINTS = Set.of(
            "/auth/register",
            "/auth/login",
            "/payments/webhook"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String path = request.getRequestURI();

        // Public endpoints
        if (PUBLIC_ENDPOINTS.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Internal Feign call
        if (path.matches(".*/orders/.*/confirm-paid")) {
            chain.doFilter(request, response);
            return;
        }

        // 3. JWT required
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            sendError(response, HttpStatus.UNAUTHORIZED, "Token required");
            return;
        }

        try {
            String token = auth.substring(7);

            Claims claims = Jwts.parser()
                    .setSigningKey(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            request.setAttribute("user-id", claims.getSubject());
            request.setAttribute("user-role", claims.get("role", String.class));

            // Admin-only: /products/**
            if (path.startsWith("/products") && !"ADMIN".equals(claims.get("role"))) {
                sendError(response, HttpStatus.FORBIDDEN, "Admin access required");
                return;
            }

            chain.doFilter(request, response);
        } catch (Exception e) {
            sendError(response, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
    }

    private void sendError(HttpServletResponse r, HttpStatus s, String msg) throws IOException {
        r.setStatus(s.value());
        r.setContentType("application/json");
        r.getWriter().write("{\"error\":\"" + msg + "\"}");
    }
}