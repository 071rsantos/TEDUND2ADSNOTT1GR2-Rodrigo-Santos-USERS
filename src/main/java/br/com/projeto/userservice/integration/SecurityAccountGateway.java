package br.com.projeto.userservice.integration;

import java.util.UUID;

import br.com.projeto.userservice.user.domain.InactivationReason;
import br.com.projeto.userservice.user.domain.User;

public interface SecurityAccountGateway {
    void synchronize(User user);
    void inactivate(UUID userId, InactivationReason reason, UUID authorId);
}
