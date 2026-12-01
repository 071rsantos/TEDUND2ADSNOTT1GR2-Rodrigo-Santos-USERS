package br.com.projeto.userservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.internal")
public record InternalKeyProperties(String key) { }
