package com.sms.auth.repository;

import com.sms.auth.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByUsernameOrEmail(String username, String email);

    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    Page<User> findByRole(User.Role role, Pageable pageable);
    Page<User> findBySchoolId(Long schoolId, Pageable pageable);
    Page<User> findBySchoolIdAndRole(Long schoolId, User.Role role, Pageable pageable);

    List<User> findByActiveTrue();
    List<User> findByRoleAndActiveTrue(User.Role role);

    @Query("""
        SELECT u FROM User u WHERE
        (LOWER(u.username) LIKE LOWER(CONCAT('%',:q,'%')) OR
         LOWER(u.email)    LIKE LOWER(CONCAT('%',:q,'%')) OR
         LOWER(u.firstName) LIKE LOWER(CONCAT('%',:q,'%')) OR
         LOWER(u.lastName)  LIKE LOWER(CONCAT('%',:q,'%')))
        """)
    Page<User> search(@Param("q") String q, Pageable pageable);

    @Modifying
    @Query("UPDATE User u SET u.failedLoginAttempts = u.failedLoginAttempts + 1 WHERE u.id = :id")
    void incrementFailedAttempts(@Param("id") Long id);

    @Modifying
    @Query("UPDATE User u SET u.failedLoginAttempts = 0, u.lockedUntil = null WHERE u.id = :id")
    void resetFailedAttempts(@Param("id") Long id);

    @Modifying
    @Query("UPDATE User u SET u.lastLoginAt = :time, u.lastLoginIp = :ip WHERE u.id = :id")
    void updateLastLogin(@Param("id") Long id,
                         @Param("time") LocalDateTime time,
                         @Param("ip") String ip);

    Optional<User> findByPasswordResetToken(String token);
    Optional<User> findByEmailVerificationToken(String token);

    long countByRole(User.Role role);
    long countByActive(boolean active);
    long countBySchoolId(Long schoolId);
}
