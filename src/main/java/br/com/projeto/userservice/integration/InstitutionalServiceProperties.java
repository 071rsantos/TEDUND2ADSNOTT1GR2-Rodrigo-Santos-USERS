package br.com.projeto.userservice.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.integrations.institutional")
public record InstitutionalServiceProperties(String baseUrl) { }
