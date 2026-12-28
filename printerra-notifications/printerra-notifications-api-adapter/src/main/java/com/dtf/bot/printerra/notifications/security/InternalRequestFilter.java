package com.dtf.bot.printerra.notifications.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class InternalRequestFilter extends OncePerRequestFilter {
    private final byte[] secret;

    public InternalRequestFilter(String token) {
        if (token == null || token.length() < 32 || token.startsWith("REPLACE_")
                || token.codePoints().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("A strong NOTIFICATIONS_ORDERS_TOKEN is required");
        }
        secret = token.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || header.length() > 4096 || !header.startsWith("Bearer ")
                || !MessageDigest.isEqual(secret, header.substring(7).getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setHeader("WWW-Authenticate", "Bearer");
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/json");
            response.getWriter().write("{\"code\":\"UNAUTHORIZED\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
