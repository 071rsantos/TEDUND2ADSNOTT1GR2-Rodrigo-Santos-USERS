package br.com.projeto.userservice.user.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import br.com.projeto.userservice.user.domain.UserInactivationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserInactivationHistoryRepository extends JpaRepository<UserInactivationHistory, UUID> {
    Page<UserInactivationHistory> findByUserId(UUID userId, Pageable pageable);

    @Query("select h from UserInactivationHistory h where h.user.id in :userIds order by h.inactivatedAt, h.id")
    List<UserInactivationHistory> findByUserIdIn(@Param("userIds") Collection<UUID> userIds);
}
