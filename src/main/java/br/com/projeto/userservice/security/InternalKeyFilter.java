package br.com.projeto.userservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class InternalKeyFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Internal-Key";
    private final InternalKeyProperties properties;

    public InternalKeyFilter(InternalKeyProperties properties) {
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        var path = request.getRequestURI();
        var context = request.getContextPath();
        if (context != null && !context.isEmpty()) path = path.substring(context.length());
        return !(path.equals("/api/internal") || path.startsWith("/api/internal/")
                || path.equals("/interno") || path.startsWith("/interno/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var received = request.getHeader(HEADER);
        if (received == null || received.isBlank()) received = request.getHeader("X-Chave-Interna");
        if (!GatewaySecretFilter.matches(properties.key(), received)) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Chave interna inválida.");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
