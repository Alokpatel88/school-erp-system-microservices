package com.sms.school.repository;

import com.sms.school.entity.School;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SchoolRepository extends JpaRepository<School, Long> {
    Optional<School> findByCode(String code);
    boolean existsByCode(String code);

    @Query("SELECT s FROM School s WHERE " +
           "LOWER(s.name) LIKE LOWER(CONCAT('%',:q,'%')) OR " +
           "LOWER(s.code) LIKE LOWER(CONCAT('%',:q,'%')) OR " +
           "LOWER(s.city) LIKE LOWER(CONCAT('%',:q,'%')) OR " +
           "LOWER(s.affiliationBoard) LIKE LOWER(CONCAT('%',:q,'%'))")
    Page<School> searchSchools(@Param("q") String q, Pageable pageable);

    Page<School> findByActive(boolean active, Pageable pageable);
}
