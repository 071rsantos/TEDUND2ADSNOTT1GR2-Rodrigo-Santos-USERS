package br.com.projeto.userservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.gateway")
public record GatewaySecretProperties(String sharedSecret) { }
