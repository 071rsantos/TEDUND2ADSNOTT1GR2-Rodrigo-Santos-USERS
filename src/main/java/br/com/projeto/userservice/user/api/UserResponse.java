package br.com.projeto.userservice.user.api;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.AcademicType;
import br.com.projeto.userservice.user.domain.User;

public record UserResponse(UUID id, String fullName, String institutionalEmail, String registration,
                           String phone, AccessProfile primaryProfile, AcademicType academicType,
                           UUID academicCenterId, Instant createdAt, boolean active, long version,
                           Set<AccessProfile> profiles) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getInstitutionalEmail(),
                user.getRegistration(), user.getPhone(), user.getPrimaryProfile(), user.getAcademicType(),
                user.getAcademicCenterId(), user.getCreatedAt(), user.isActive(), user.getVersion(), user.profiles());
    }
}
