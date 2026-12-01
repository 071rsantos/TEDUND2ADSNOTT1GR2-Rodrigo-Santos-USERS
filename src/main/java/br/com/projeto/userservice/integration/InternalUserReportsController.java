package br.com.projeto.userservice.integration;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.AcademicType;
import br.com.projeto.userservice.user.domain.InactivationReason;
import br.com.projeto.userservice.user.domain.User;
import br.com.projeto.userservice.user.domain.UserInactivationHistory;
import br.com.projeto.userservice.user.repository.UserInactivationHistoryRepository;
import br.com.projeto.userservice.user.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/interno/relatorios")
public class InternalUserReportsController {
    private final UserRepository users;
    private final UserInactivationHistoryRepository histories;

    public InternalUserReportsController(UserRepository users, UserInactivationHistoryRepository histories) {
        this.users = users;
        this.histories = histories;
    }

    @GetMapping("/docentes")
    @Transactional(readOnly = true)
    public TeacherReportResponse teachers() {
        var teachers = users.findByAcademicType(AcademicType.PROFESSOR, Sort.by("fullName", "id"));
        var ids = teachers.stream().map(User::getId).toList();
        var inactivations = ids.isEmpty() ? List.<UserInactivationHistory>of() : histories.findByUserIdIn(ids);
        return new TeacherReportResponse(teachers.stream().map(TeacherReportItem::from).toList(),
                inactivations.stream().map(InactivationReportItem::from).toList());
    }

    public record TeacherReportResponse(List<TeacherReportItem> docentes,
                                        List<InactivationReportItem> inativacoes) { }

    public record TeacherReportItem(UUID id, String nomeCompleto, String emailInstitucional,
                                    String matriculaRegistro, String telefone, AccessProfile perfilAcesso,
                                    AcademicType tipoAcademico, UUID centroAcademicoId, Instant criadoEm,
                                    boolean ativo, long versao, Set<AccessProfile> perfisAcesso) {
        static TeacherReportItem from(User user) {
            return new TeacherReportItem(user.getId(), user.getFullName(), user.getInstitutionalEmail(),
                    user.getRegistration(), user.getPhone(), user.getPrimaryProfile(), user.getAcademicType(),
                    user.getAcademicCenterId(), user.getCreatedAt(), user.isActive(), user.getVersion(), user.profiles());
        }
    }

    public record InactivationReportItem(UUID id, UUID usuarioId, InactivationReason motivo,
                                         UUID autorId, Instant inativadoEm) {
        static InactivationReportItem from(UserInactivationHistory history) {
            return new InactivationReportItem(history.getId(), history.getUser().getId(), history.getReason(),
                    history.getAuthorId(), history.getInactivatedAt());
        }
    }
}
