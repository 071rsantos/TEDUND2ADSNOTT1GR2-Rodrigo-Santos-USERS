package br.com.projeto.userservice.auth.service;

import java.time.Clock;
import java.util.UUID;

import br.com.projeto.userservice.auth.api.AuthenticatedUserResponse;
import br.com.projeto.userservice.auth.api.LoginRequest;
import br.com.projeto.userservice.auth.api.LoginResponse;
import br.com.projeto.userservice.auth.api.RefreshTokenRequest;
import br.com.projeto.userservice.security.JwtProperties;
import br.com.projeto.userservice.security.UserPrincipal;
import br.com.projeto.userservice.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;
    private final UserRepository users;
    private final JwtProperties properties;
    private final Clock clock;

    public AuthenticationService(AuthenticationManager authenticationManager, JwtEncoder jwtEncoder,
                                 JwtDecoder jwtDecoder, UserRepository users, JwtProperties properties, Clock clock) {
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.jwtDecoder = jwtDecoder;
        this.users = users;
        this.properties = properties;
        this.clock = clock;
    }

    public LoginResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.identifier(), request.password()));
        return issueTokens((UserPrincipal) authentication.getPrincipal());
    }

    @Transactional(readOnly = true)
    public LoginResponse refresh(RefreshTokenRequest request) {
        Jwt jwt;
        try { jwt = jwtDecoder.decode(request.refreshToken()); }
        catch (JwtException | IllegalArgumentException exception) {
            throw new BadCredentialsException("Token de atualização inválido ou expirado.");
        }
        if (!"REFRESH".equals(jwt.getClaimAsString("token_type"))) {
            throw new BadCredentialsException("Token de atualização inválido.");
        }
        UUID id;
        try { id = UUID.fromString(jwt.getSubject()); }
        catch (RuntimeException exception) { throw new BadCredentialsException("Token de atualização inválido."); }
        var user = users.findById(id).filter(u -> u.isActive())
                .orElseThrow(() -> new BadCredentialsException("Usuário inativo ou inexistente."));
        return issueTokens(new UserPrincipal(user, false));
    }

    private LoginResponse issueTokens(UserPrincipal principal) {
        var now = clock.instant();
        var access = JwtClaimsSet.builder().issuer(properties.issuer()).subject(principal.id().toString())
                .issuedAt(now).expiresAt(now.plus(properties.duration())).claim("token_type", "ACCESS")
                .id(UUID.randomUUID().toString()).build();
        var refresh = JwtClaimsSet.builder().issuer(properties.issuer()).subject(principal.id().toString())
                .issuedAt(now).expiresAt(now.plus(properties.refreshDuration())).claim("token_type", "REFRESH")
                .id(UUID.randomUUID().toString()).build();
        var accessToken = jwtEncoder.encode(JwtEncoderParameters.from(
                org.springframework.security.oauth2.jwt.JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), access));
        var refreshToken = jwtEncoder.encode(JwtEncoderParameters.from(
                org.springframework.security.oauth2.jwt.JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), refresh));
        return new LoginResponse(accessToken.getTokenValue(), refreshToken.getTokenValue(), "Bearer",
                properties.duration().toSeconds(), AuthenticatedUserResponse.from(principal));
    }
}
