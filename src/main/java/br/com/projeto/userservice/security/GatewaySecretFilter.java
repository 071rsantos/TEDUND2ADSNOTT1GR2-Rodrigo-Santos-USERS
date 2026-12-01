package br.com.projeto.userservice.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class GatewaySecretFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Gateway-Secret";
    private final GatewaySecretProperties properties;

    public GatewaySecretFilter(GatewaySecretProperties properties) {
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        var path = path(request);
        return !path.startsWith("/api/") || path.equals("/api/internal") || path.startsWith("/api/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!matches(properties.sharedSecret(), request.getHeader(HEADER))) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Gateway secret inválido.");
            return;
        }
        filterChain.doFilter(request, response);
    }

    static boolean matches(String expected, String received) {
        if (expected == null || expected.isBlank() || received == null || received.isBlank()) return false;
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8));
    }

    private static String path(HttpServletRequest request) {
        var context = request.getContextPath();
        var uri = request.getRequestURI();
        return context == null || context.isEmpty() ? uri : uri.substring(context.length());
    }
}
