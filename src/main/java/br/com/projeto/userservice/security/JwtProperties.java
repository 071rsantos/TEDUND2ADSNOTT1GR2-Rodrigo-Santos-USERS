package br.com.projeto.userservice.security;

import java.net.URI;
import java.time.Duration;
import java.util.Base64;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.jwt")
public record JwtProperties(String issuer, String secretBase64, Duration duration,
                            Duration refreshDuration, boolean cookiesEnabled) {
    public JwtProperties {
        if (issuer == null || issuer.isBlank() || !URI.create(issuer).isAbsolute()) {
            throw new IllegalArgumentException("JWT_ISSUER deve ser uma URI absoluta.");
        }
        if (duration == null || duration.isZero() || duration.isNegative()
                || refreshDuration == null || refreshDuration.isZero() || refreshDuration.isNegative()) {
            throw new IllegalArgumentException("As durações JWT devem ser positivas.");
        }
        try {
            if (secretBase64 == null || Base64.getDecoder().decode(secretBase64).length < 32) throw new IllegalArgumentException();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("JWT_SECRET_BASE64 deve conter pelo menos 32 bytes em Base64.");
        }
    }
    @Override public String toString() {
        return "JwtProperties[issuer=" + issuer + ", secretBase64=omitted, duration=" + duration
                + ", refreshDuration=" + refreshDuration + ", cookiesEnabled=" + cookiesEnabled + "]";
    }
}
