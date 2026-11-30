package br.com.projeto.userservice.user.repository;

import java.util.UUID;

import br.com.projeto.userservice.user.domain.UserInactivationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserInactivationHistoryRepository extends JpaRepository<UserInactivationHistory, UUID> {
    Page<UserInactivationHistory> findByUserId(UUID userId, Pageable pageable);
}
