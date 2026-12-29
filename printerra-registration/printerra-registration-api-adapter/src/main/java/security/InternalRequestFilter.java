package security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;

public class InternalRequestFilter extends OncePerRequestFilter {
    private static final String PREFIX = "Bearer ";
    private static final String REGISTER = "/internal/users/register";
    private static final String EXECUTOR = "/internal/users/executor";
    private static final Pattern TELEGRAM_LOOKUP =
            Pattern.compile("/internal/users/telegram/[^/]+(?:/allowed)?");

    private final byte[] authorizationToken;
    private final byte[] ordersToken;

    public InternalRequestFilter(String authorizationToken, String ordersToken) {
        this.authorizationToken = validateSecret(authorizationToken);
        this.ordersToken = validateSecret(ordersToken);
        if (MessageDigest.isEqual(this.authorizationToken, this.ordersToken)) {
            throw new IllegalArgumentException("Internal service tokens must be different");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(PREFIX)) {
            reject(response, 401, "UNAUTHORIZED");
            return;
        }

        byte[] token = header.substring(PREFIX.length()).getBytes(StandardCharsets.UTF_8);
        boolean authorization = MessageDigest.isEqual(authorizationToken, token);
        boolean orders = MessageDigest.isEqual(ordersToken, token);

        if (!authorization && !orders) {
            reject(response, 401, "UNAUTHORIZED");
            return;
        }

        String path = request.getServletPath();
        String method = request.getMethod();
        boolean allowedRead = "GET".equals(method)
                && (EXECUTOR.equals(path) || TELEGRAM_LOOKUP.matcher(path).matches());
        boolean allowedRegistration = authorization
                && "POST".equals(method) && REGISTER.equals(path);

        boolean adminRoute = authorization && (
                ("/internal/admin/users".equals(path) && ("GET".equals(method)||"POST".equals(method)))
                || (path.matches("/internal/admin/users/[1-9][0-9]{0,15}") && ("PATCH".equals(method)||"DELETE".equals(method)))
                || ("/internal/admin/default-executor".equals(path) && "PUT".equals(method)));
        if (!allowedRead && !allowedRegistration && !adminRoute) {
            reject(response, 403, "FORBIDDEN");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private static byte[] validateSecret(String token) {
        if (token == null || token.length() < 32
                || token.codePoints().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Internal tokens must contain at least 32 characters without whitespace");
        }
        return token.getBytes(StandardCharsets.UTF_8);
    }

    private static void reject(HttpServletResponse response, int status, String code)
            throws IOException {
        response.setStatus(status);
        if (status == 401) {
            response.setHeader("WWW-Authenticate", "Bearer");
        }
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json");
        response.getWriter().write("{\"code\":\"" + code + "\"}");
    }
}
