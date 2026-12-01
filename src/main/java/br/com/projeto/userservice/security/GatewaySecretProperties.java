package br.com.projeto.userservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.gateway")
public record GatewaySecretProperties(String sharedSecret) {
    public GatewaySecretProperties {
        if (sharedSecret != null && !sharedSecret.isBlank() && sharedSecret.length() < 32) {
            throw new IllegalArgumentException("GATEWAY_SHARED_SECRET deve conter pelo menos 32 caracteres.");
        }
    }
}
