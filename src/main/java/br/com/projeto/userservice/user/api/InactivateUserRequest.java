package br.com.projeto.userservice.user.api;

import br.com.projeto.userservice.user.domain.InactivationReason;
import jakarta.validation.constraints.NotNull;

public record InactivateUserRequest(@NotNull InactivationReason reason) { }
