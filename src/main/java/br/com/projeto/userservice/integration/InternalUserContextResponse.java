package br.com.projeto.userservice.integration;

import java.util.Set;
import java.util.UUID;
import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.AcademicType;

public record InternalUserContextResponse(UUID id, String fullName, boolean active, AcademicType academicType,
                                          UUID academicCenterId, Set<String> profiles) {
    public static InternalUserContextResponse from(br.com.projeto.userservice.user.domain.User user) {
        return new InternalUserContextResponse(user.getId(), user.getFullName(), user.isActive(), user.getAcademicType(),
                user.getAcademicCenterId(), user.profiles().stream().map(Enum::name).collect(java.util.stream.Collectors.toUnmodifiableSet()));
    }
}
