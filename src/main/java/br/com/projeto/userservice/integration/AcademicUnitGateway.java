package br.com.projeto.userservice.integration;

import java.util.UUID;

public interface AcademicUnitGateway {
    void requireActive(UUID academicCenterId);
}
