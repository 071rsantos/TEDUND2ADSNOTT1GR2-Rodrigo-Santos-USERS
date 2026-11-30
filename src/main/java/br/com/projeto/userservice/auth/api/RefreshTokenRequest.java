package br.com.projeto.userservice.auth.api;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(@NotBlank String refreshToken) {
    @Override public String toString() { return "RefreshTokenRequest[token=omitted]"; }
}
