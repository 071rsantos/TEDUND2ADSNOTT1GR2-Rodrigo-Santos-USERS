package br.com.projeto.userservice.security;

import java.util.UUID;

import br.com.projeto.userservice.user.repository.UserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UserJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final UserRepository repository;
    public UserJwtConverter(UserRepository repository) { this.repository = repository; }

    @Override
    @Transactional(readOnly = true)
    public AbstractAuthenticationToken convert(Jwt jwt) {
        if ("REFRESH".equals(jwt.getClaimAsString("token_type"))) {
            throw new InvalidBearerTokenException("Token de tipo inválido.");
        }
        UUID id;
        try { id = UUID.fromString(jwt.getSubject()); }
        catch (RuntimeException exception) { throw new InvalidBearerTokenException("Token inválido."); }
        var user = repository.findById(id).filter(u -> u.isActive())
                .orElseThrow(() -> new InvalidBearerTokenException("Token inválido."));
        var principal = new UserPrincipal(user, false);
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
    }
}
