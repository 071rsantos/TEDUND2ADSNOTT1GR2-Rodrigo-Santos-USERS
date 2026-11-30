package br.com.projeto.userservice.auth.api;

import java.util.Set;
import java.util.UUID;

import br.com.projeto.userservice.security.UserPrincipal;
import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.AcademicType;
import br.com.projeto.userservice.user.domain.User;

public record AuthenticatedUserResponse(UUID id, String institutionalEmail, String registration,
                                        AccessProfile primaryProfile, String fullName,
                                        AcademicType academicType, Set<AccessProfile> profiles) {
    public static AuthenticatedUserResponse from(UserPrincipal principal) {
        return new AuthenticatedUserResponse(principal.id(), principal.email(), principal.registration(),
                principal.primaryProfile(), principal.fullName(), principal.academicType(), principal.profiles());
    }
    public static AuthenticatedUserResponse from(User user) {
        return new AuthenticatedUserResponse(user.getId(), user.getInstitutionalEmail(), user.getRegistration(),
                user.getPrimaryProfile(), user.getFullName(), user.getAcademicType(), user.profiles());
    }
}
