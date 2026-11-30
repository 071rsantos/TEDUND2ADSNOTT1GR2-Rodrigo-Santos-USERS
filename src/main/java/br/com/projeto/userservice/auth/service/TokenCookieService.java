package br.com.projeto.userservice.auth.service;

import java.time.Duration;

import br.com.projeto.userservice.auth.api.LoginResponse;
import br.com.projeto.userservice.auth.api.RefreshTokenRequest;
import br.com.projeto.userservice.security.JwtProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class TokenCookieService {
    private final JwtProperties properties;
    public TokenCookieService(JwtProperties properties) { this.properties = properties; }

    public ResponseEntity<LoginResponse> addCookies(LoginResponse response, HttpServletRequest request) {
        var builder = ResponseEntity.ok();
        if (properties.cookiesEnabled() || "cookie".equalsIgnoreCase(request.getHeader("X-Auth-Transport"))) {
            var secure = request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"));
            builder.header(HttpHeaders.SET_COOKIE, cookie("access_token", response.accessToken(), "/", properties.duration(), secure, "Lax").toString());
            builder.header(HttpHeaders.SET_COOKIE, cookie("refresh_token", response.refreshToken(), "/api/auth", properties.refreshDuration(), secure, "Strict").toString());
        }
        return builder.body(response);
    }

    public ResponseEntity<Void> clearCookies(HttpServletRequest request) {
        var secure = request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("access_token", "", "/", Duration.ZERO, secure, "Lax").toString())
                .header(HttpHeaders.SET_COOKIE, cookie("refresh_token", "", "/api/auth", Duration.ZERO, secure, "Strict").toString())
                .build();
    }

    public String resolveRefreshToken(RefreshTokenRequest body, String cookie) {
        return body != null && body.refreshToken() != null && !body.refreshToken().isBlank() ? body.refreshToken() : cookie;
    }

    private ResponseCookie cookie(String name, String value, String path, Duration maxAge, boolean secure, String sameSite) {
        return ResponseCookie.from(name, value).httpOnly(true).secure(secure).path(path)
                .maxAge(maxAge).sameSite(sameSite).build();
    }
}
