package br.com.projeto.userservice.user.api;

import java.time.Instant;
import java.util.UUID;

import br.com.projeto.userservice.user.domain.InactivationReason;
import br.com.projeto.userservice.user.domain.UserInactivationHistory;

public record InactivationHistoryResponse(UUID id, UUID userId, InactivationReason reason,
                                          UUID authorId, Instant inactivatedAt) {
    public static InactivationHistoryResponse from(UserInactivationHistory history) {
        return new InactivationHistoryResponse(history.getId(), history.getUser().getId(), history.getReason(),
                history.getAuthorId(), history.getInactivatedAt());
    }
}
