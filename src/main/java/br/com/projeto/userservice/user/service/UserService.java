package br.com.projeto.userservice.user.service;

import java.time.Clock;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import br.com.projeto.userservice.integration.AcademicUnitGateway;
import br.com.projeto.userservice.integration.SecurityAccountGateway;
import br.com.projeto.userservice.security.CurrentUser;
import br.com.projeto.userservice.shared.BusinessException;
import br.com.projeto.userservice.shared.PageResponse;
import br.com.projeto.userservice.user.api.InactivateUserRequest;
import br.com.projeto.userservice.user.api.InactivationHistoryResponse;
import br.com.projeto.userservice.user.api.UserCreateRequest;
import br.com.projeto.userservice.user.api.UserResponse;
import br.com.projeto.userservice.user.api.UserUpdateRequest;
import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.AcademicType;
import br.com.projeto.userservice.user.domain.User;
import br.com.projeto.userservice.user.domain.UserInactivationHistory;
import br.com.projeto.userservice.user.repository.UserInactivationHistoryRepository;
import br.com.projeto.userservice.user.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {
    private final UserRepository users;
    private final UserInactivationHistoryRepository histories;
    private final PasswordEncoder passwordEncoder;
    private final AcademicUnitGateway academicUnitGateway;
    private final CurrentUser currentUser;
    private final SecurityAccountGateway securityAccounts;
    private final Clock clock;

    public UserService(UserRepository users, UserInactivationHistoryRepository histories,
                       PasswordEncoder passwordEncoder, AcademicUnitGateway academicUnitGateway,
                       CurrentUser currentUser, SecurityAccountGateway securityAccounts, Clock clock) {
        this.users = users;
        this.histories = histories;
        this.passwordEncoder = passwordEncoder;
        this.academicUnitGateway = academicUnitGateway;
        this.currentUser = currentUser;
        this.securityAccounts = securityAccounts;
        this.clock = clock;
    }

    /** Mantém a construção direta usada por consumidores legados e testes unitários. */
    public UserService(UserRepository users, UserInactivationHistoryRepository histories,
                       PasswordEncoder passwordEncoder, AcademicUnitGateway academicUnitGateway,
                       CurrentUser currentUser, Clock clock) {
        this(users, histories, passwordEncoder, academicUnitGateway, currentUser,
                new SecurityAccountGateway() {
                    @Override public void synchronize(User user) { }
                    @Override public void inactivate(UUID userId, br.com.projeto.userservice.user.domain.InactivationReason reason,
                                                     UUID authorId) { }
                }, clock);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public UserResponse create(UserCreateRequest request) {
        validateIdentifiers(null, request.institutionalEmail(), request.registration());
        var profiles = profiles(request.primaryProfile(), request.additionalProfiles());
        validateAcademicLink(null, true, profiles, request.academicType(), request.academicCenterId());
        var user = new User(request.fullName(), normalizedEmail(request.institutionalEmail()), request.registration(),
                request.phone(), passwordEncoder.encode(request.password()), request.primaryProfile(),
                request.academicType(), request.academicCenterId(), clock.instant());
        user.setAdditionalProfiles(profiles);
        var saved = users.saveAndFlush(user);
        securityAccounts.synchronize(saved);
        return UserResponse.from(saved);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public UserResponse update(UUID id, UserUpdateRequest request) {
        var user = findForUpdate(id);
        validateIdentifiers(id, request.institutionalEmail(), request.registration());
        if (request.password() != null && request.password().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "A senha não pode estar em branco.");
        }
        var profiles = profiles(request.primaryProfile(), request.additionalProfiles());
        validateAcademicLink(id, user.isActive(), profiles, request.academicType(), request.academicCenterId());
        user.update(request.fullName(), normalizedEmail(request.institutionalEmail()), request.registration(), request.phone(),
                request.primaryProfile(), request.academicType(), request.academicCenterId(),
                request.password() == null ? null : passwordEncoder.encode(request.password()));
        user.setAdditionalProfiles(profiles);
        users.flush();
        securityAccounts.synchronize(user);
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public UserResponse find(UUID id) { return UserResponse.from(findOrThrow(id)); }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(int page, int size) {
        validatePagination(page, size);
        return PageResponse.from(users.findAll(PageRequest.of(page, size, Sort.by("registration", "id")))
                .map(UserResponse::from));
    }

    public UserResponse inactivate(UUID id, InactivateUserRequest request) {
        var user = findForUpdate(id);
        if (user.isActive()) {
            histories.save(new UserInactivationHistory(user, request.reason(), currentUser.id(), clock.instant()));
            user.inactivate();
            users.flush();
            securityAccounts.inactivate(id, request.reason(), currentUser.id());
        }
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<InactivationHistoryResponse> history(UUID id, int page, int size) {
        findOrThrow(id);
        validatePagination(page, size);
        return PageResponse.from(histories.findByUserId(id, PageRequest.of(page, size,
                Sort.by("inactivatedAt", "id"))).map(InactivationHistoryResponse::from));
    }

    private User findOrThrow(UUID id) {
        return users.findById(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
    }

    private User findForUpdate(UUID id) {
        return users.findByIdForUpdate(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
    }

    private void validateIdentifiers(UUID id, String email, String registration) {
        if (users.existsIdentifierConflict(id, normalizedEmail(email), registration)) {
            throw new BusinessException(HttpStatus.CONFLICT, "E-mail ou matrícula em conflito com outro usuário.");
        }
    }

    private void validateAcademicLink(UUID id, boolean active, Set<AccessProfile> profiles,
                                      AcademicType type, UUID centerId) {
        boolean finalUser = profiles.contains(AccessProfile.USUARIO);
        boolean collaborator = profiles.contains(AccessProfile.COLABORADOR);
        if ((finalUser && type == null) || (!finalUser && type != null)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Tipo acadêmico incompatível com o perfil de acesso.");
        }
        if (collaborator && centerId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Colaboradores devem estar vinculados a um centro acadêmico.");
        }
        if (type != null && centerId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Alunos e professores devem estar vinculados a um centro acadêmico.");
        }
        if (centerId == null) return;
        academicUnitGateway.requireActive(centerId);
        if (active && collaborator && users.existsActiveProfileInCenter(centerId, id, AccessProfile.COLABORADOR)) {
            throw new BusinessException(HttpStatus.CONFLICT, "O centro acadêmico já possui um colaborador ativo.");
        }
    }

    private static Set<AccessProfile> profiles(AccessProfile primary, Set<AccessProfile> additional) {
        var profiles = EnumSet.of(primary);
        if (additional != null) profiles.addAll(additional);
        return profiles;
    }

    private static String normalizedEmail(String email) { return email.toLowerCase(Locale.ROOT); }

    private static void validatePagination(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Paginação inválida: tamanho deve estar entre 1 e 100.");
        }
    }
}
