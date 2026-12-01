package br.com.projeto.userservice.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.integrations.security")
public record SecurityServiceProperties(String baseUrl) { }
