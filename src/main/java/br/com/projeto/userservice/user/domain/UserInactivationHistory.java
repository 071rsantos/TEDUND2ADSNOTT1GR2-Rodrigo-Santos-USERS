package br.com.projeto.userservice.user.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

@Entity
@Table(name = "historico_inativacoes_usuarios")
public class UserInactivationHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private InactivationReason reason;

    @Column(name = "autor_id", nullable = false, updatable = false)
    private UUID authorId;

    @Column(name = "inativado_em", nullable = false, updatable = false)
    private Instant inactivatedAt;

    protected UserInactivationHistory() { }

    public UserInactivationHistory(User user, InactivationReason reason, UUID authorId, Instant inactivatedAt) {
        this.user = user;
        this.reason = reason;
        this.authorId = authorId;
        this.inactivatedAt = inactivatedAt;
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public InactivationReason getReason() { return reason; }
    public UUID getAuthorId() { return authorId; }
    public Instant getInactivatedAt() { return inactivatedAt; }
}
