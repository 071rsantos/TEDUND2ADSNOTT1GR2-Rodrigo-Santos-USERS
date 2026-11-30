package br.com.projeto.userservice.user.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.AcademicType;
import br.com.projeto.userservice.user.domain.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") UUID id);

    @Query("select (count(u) > 0) from User u where (:id is null or u.id <> :id) and "
            + "(lower(u.institutionalEmail) = lower(:email) or u.registration = :registration)")
    boolean existsIdentifierConflict(@Param("id") UUID id, @Param("email") String email,
                                     @Param("registration") String registration);

    @Query("select (count(u) > 0) from User u where u.ativo = true and "
            + "(u.primaryProfile = :profile or :profile member of u.additionalProfiles) "
            + "and u.academicCenterId = :centerId and (:id is null or u.id <> :id)")
    boolean existsActiveProfileInCenter(@Param("centerId") UUID centerId, @Param("id") UUID id,
                                        @Param("profile") AccessProfile profile);

    @Query("select u from User u where u.institutionalEmail = :email or u.registration = :registration")
    List<User> findByIdentifier(@Param("email") String email, @Param("registration") String registration);

    List<User> findByAcademicType(AcademicType type, org.springframework.data.domain.Sort sort);

    @Query("select u from User u where u.academicType = br.com.projeto.userservice.user.domain.AcademicType.PROFESSOR "
            + "or u.primaryProfile = br.com.projeto.userservice.user.domain.AccessProfile.COLABORADOR "
            + "or br.com.projeto.userservice.user.domain.AccessProfile.COLABORADOR member of u.additionalProfiles "
            + "order by u.fullName, u.id")
    List<User> findTeachingStaff();

    Page<User> findAll(Pageable pageable);
}
