package br.com.projeto.userservice.user.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "usuarios", uniqueConstraints = {
        @UniqueConstraint(name = "uk_usuarios_email", columnNames = "email_institucional"),
        @UniqueConstraint(name = "uk_usuarios_matricula", columnNames = "matricula_registro")
})
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "email_institucional", nullable = false, length = 254)
    private String institutionalEmail;

    @Column(name = "matricula_registro", nullable = false, length = 100)
    private String registration;

    @Column(name = "senha_hash", nullable = false, length = 60)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "perfil_acesso", nullable = false, length = 20)
    private AccessProfile primaryProfile;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_perfis_adicionais", joinColumns = @JoinColumn(name = "usuario_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "perfil", nullable = false, length = 20)
    private Set<AccessProfile> additionalProfiles = new HashSet<>();

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "nome_completo", nullable = false, length = 200)
    private String fullName;

    @Column(name = "telefone", nullable = false, length = 40)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_academico", length = 20)
    private AcademicType academicType;

    /** Identificador externo: o centro acadêmico pertence ao serviço institucional. */
    @Column(name = "centro_academico_id")
    private UUID academicCenterId;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected User() { }

    public User(String fullName, String institutionalEmail, String registration, String phone,
                String passwordHash, AccessProfile primaryProfile, AcademicType academicType,
                UUID academicCenterId, Instant createdAt) {
        this.fullName = fullName;
        this.institutionalEmail = institutionalEmail;
        this.registration = registration;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.primaryProfile = primaryProfile;
        this.academicType = academicType;
        this.academicCenterId = academicCenterId;
        this.ativo = true;
        this.createdAt = createdAt;
    }

    public void update(String fullName, String email, String registration, String phone,
                       AccessProfile profile, AcademicType academicType, UUID centerId, String newHash) {
        this.fullName = fullName;
        this.institutionalEmail = email;
        this.registration = registration;
        this.phone = phone;
        this.primaryProfile = profile;
        this.academicType = academicType;
        this.academicCenterId = centerId;
        additionalProfiles.remove(profile);
        if (newHash != null) this.passwordHash = newHash;
    }

    public void setAdditionalProfiles(Collection<AccessProfile> profiles) {
        additionalProfiles.clear();
        if (profiles != null) {
            profiles.stream().filter(p -> p != null && p != primaryProfile).forEach(additionalProfiles::add);
        }
    }

    public void inactivate() { this.ativo = false; }

    public Set<AccessProfile> profiles() {
        var profiles = EnumSet.of(primaryProfile);
        profiles.addAll(additionalProfiles);
        return profiles;
    }

    public boolean hasProfile(AccessProfile profile) {
        return primaryProfile == profile || additionalProfiles.contains(profile);
    }

    @PrePersist
    @PreUpdate
    void normalizeEmail() {
        if (institutionalEmail != null) institutionalEmail = institutionalEmail.toLowerCase(Locale.ROOT);
    }

    public UUID getId() { return id; }
    public String getInstitutionalEmail() { return institutionalEmail; }
    public String getRegistration() { return registration; }
    public String getPasswordHash() { return passwordHash; }
    public AccessProfile getPrimaryProfile() { return primaryProfile; }
    public boolean isActive() { return ativo; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public AcademicType getAcademicType() { return academicType; }
    public UUID getAcademicCenterId() { return academicCenterId; }
    public Instant getCreatedAt() { return createdAt; }
    public long getVersion() { return version; }
}
