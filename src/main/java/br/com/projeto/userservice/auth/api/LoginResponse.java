package br.com.projeto.userservice.auth.api;

public record LoginResponse(String accessToken, String refreshToken, String tokenType,
                            long expiresIn, AuthenticatedUserResponse user) {
    @Override public String toString() { return "LoginResponse[token=omitted, refreshToken=omitted]"; }
}
