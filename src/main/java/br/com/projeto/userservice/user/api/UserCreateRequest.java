package br.com.projeto.userservice.user.api;

import java.util.Set;
import java.util.UUID;

import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.AcademicType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank @Size(max = 200) String fullName,
        @NotBlank @Email @Size(max = 254) String institutionalEmail,
        @NotBlank @Size(max = 100) String registration,
        @NotBlank @Size(max = 40) String phone,
        @NotBlank @Size(max = 72) String password,
        @NotNull AccessProfile primaryProfile,
        AcademicType academicType,
        UUID academicCenterId,
        @Size(max = 2) Set<@NotNull AccessProfile> additionalProfiles) {
    @Override public String toString() { return "UserCreateRequest[credentials=omitted]"; }
}
