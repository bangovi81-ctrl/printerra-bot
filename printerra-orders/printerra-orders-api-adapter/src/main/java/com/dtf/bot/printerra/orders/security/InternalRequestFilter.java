package com.dtf.bot.printerra.orders.security;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.jspecify.annotations.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
public final class InternalRequestFilter extends OncePerRequestFilter {
    private final byte[] secret;
    public InternalRequestFilter(String token){
        if(token==null||token.length()<32||token.startsWith("REPLACE_")||token.codePoints().anyMatch(Character::isWhitespace))
            throw new IllegalArgumentException("ORDERS_NOTIFICATIONS_TOKEN required");
        secret=token.getBytes(StandardCharsets.UTF_8);
    }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                              @NonNull FilterChain chain)throws ServletException,IOException{
        String header=request.getHeader("Authorization");
        if(header==null||header.length()>4096||!header.startsWith("Bearer ")
                ||!MessageDigest.isEqual(secret,header.substring(7).getBytes(StandardCharsets.UTF_8))){
            response.setStatus(401);response.setHeader("WWW-Authenticate","Bearer");
            response.setCharacterEncoding("UTF-8");response.setContentType("application/json");
            response.getWriter().write("{\"code\":\"UNAUTHORIZED\"}");return;
        }
        // Restrict the service credential to exactly the callback operation.
        if(!"POST".equals(request.getMethod())||!request.getServletPath().matches("/internal/orders/[0-9]{5}/start")){
            response.setStatus(403);response.setContentType("application/json");
            response.getWriter().write("{\"code\":\"FORBIDDEN\"}");return;
        }
        chain.doFilter(request,response);
    }
}
