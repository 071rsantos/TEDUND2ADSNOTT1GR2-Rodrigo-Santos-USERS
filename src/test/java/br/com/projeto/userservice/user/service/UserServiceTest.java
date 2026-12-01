package br.com.projeto.userservice.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import br.com.projeto.userservice.integration.AcademicUnitGateway;
import br.com.projeto.userservice.integration.SecurityAccountGateway;
import br.com.projeto.userservice.security.CurrentUser;
import br.com.projeto.userservice.security.UserPrincipal;
import br.com.projeto.userservice.shared.BusinessException;
import br.com.projeto.userservice.user.api.InactivateUserRequest;
import br.com.projeto.userservice.user.api.UserCreateRequest;
import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.InactivationReason;
import br.com.projeto.userservice.user.domain.User;
import br.com.projeto.userservice.user.repository.UserInactivationHistoryRepository;
import br.com.projeto.userservice.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock UserRepository users;
    @Mock UserInactivationHistoryRepository histories;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AcademicUnitGateway academicUnitGateway;
    @Mock SecurityAccountGateway securityAccountGateway;
    @Mock CurrentUser currentUser;

    UserService service;
    Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        service = new UserService(users, histories, passwordEncoder, academicUnitGateway, currentUser,
                securityAccountGateway, clock);
        lenient().when(passwordEncoder.encode("senha" )).thenReturn("$2b$12$hash");
    }

    @Test
    void createsAdministratorWithoutExternalCenter() {
        when(users.existsIdentifierConflict(null, "admin@teste.local", "admin")).thenReturn(false);
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(new UserCreateRequest("Admin", "admin@teste.local", "admin", "71999999999",
                "senha", AccessProfile.ADMINISTRADOR, null, null, null));

        assertThat(response.institutionalEmail()).isEqualTo("admin@teste.local");
        assertThat(response.profiles()).containsExactly(AccessProfile.ADMINISTRADOR);
        verify(academicUnitGateway, never()).requireActive(any());
    }

    @Test
    void rejectsAcademicUserWithoutAcademicCenter() {
        var request = new UserCreateRequest("Aluno", "aluno@teste.local", "aluno", "71999999999", "senha",
                AccessProfile.USUARIO, br.com.projeto.userservice.user.domain.AcademicType.ALUNO, null, null);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).status()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void rejectsDuplicateIdentifiersBeforePersisting() {
        when(users.existsIdentifierConflict(null, "admin@teste.local", "admin")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new UserCreateRequest("Admin", "ADMIN@TESTE.LOCAL", "admin", "71999999999",
                "senha", AccessProfile.ADMINISTRADOR, null, null, null))).isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).getMessage()).contains("conflito"));
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void inactivationCreatesImmutableHistoryAndUsesAuthenticatedAuthor() {
        var id = UUID.randomUUID();
        var author = UUID.randomUUID();
        var user = new User("Pessoa", "pessoa@teste.local", "pessoa", "71999999999", "$2b$12$hash",
                AccessProfile.USUARIO, br.com.projeto.userservice.user.domain.AcademicType.ALUNO,
                UUID.randomUUID(), clock.instant());
        when(users.findByIdForUpdate(id)).thenReturn(Optional.of(user));
        when(currentUser.id()).thenReturn(author);

        var response = service.inactivate(id, new InactivateUserRequest(InactivationReason.DESLIGAMENTO));

        assertThat(response.active()).isFalse();
        verify(histories).save(any());
        verify(users).flush();
    }
}
