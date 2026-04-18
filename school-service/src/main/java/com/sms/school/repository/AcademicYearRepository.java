package com.sms.school.repository;

import com.sms.school.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    List<AcademicYear> findBySchoolIdAndActiveTrueOrderByStartDateDesc(Long schoolId);
    Optional<AcademicYear> findBySchoolIdAndCurrentTrue(Long schoolId);
    boolean existsBySchoolIdAndYearLabel(Long schoolId, String yearLabel);
}
