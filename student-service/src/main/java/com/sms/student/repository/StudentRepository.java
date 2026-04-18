package com.sms.student.repository;

import com.sms.student.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByAdmissionNumber(String admissionNumber);
    boolean existsByEmail(String email);

    Page<Student> findByAcademicYear(String academicYear, Pageable pageable);

    Page<Student> findByClassNameAndAcademicYear(String className, String academicYear, Pageable pageable);

    Page<Student> findByClassNameAndSectionAndAcademicYear(
            String className, String section, String academicYear, Pageable pageable);

    @Query("""
        SELECT s FROM Student s WHERE s.academicYear = :ay
        AND (
            LOWER(s.firstName)  LIKE LOWER(CONCAT('%',:q,'%')) OR
            LOWER(s.lastName)   LIKE LOWER(CONCAT('%',:q,'%')) OR
            LOWER(s.admissionNumber) LIKE LOWER(CONCAT('%',:q,'%')) OR
            LOWER(s.phone)      LIKE LOWER(CONCAT('%',:q,'%')) OR
            LOWER(s.guardianName) LIKE LOWER(CONCAT('%',:q,'%')) OR
            LOWER(s.guardianPhone) LIKE LOWER(CONCAT('%',:q,'%'))
        )
    """)
    Page<Student> search(@Param("q") String query, @Param("ay") String academicYear, Pageable pageable);

    @Query("SELECT s FROM Student s WHERE s.academicYear = :ay AND s.totalFeesBalance > 0")
    Page<Student> findDefaulters(@Param("ay") String academicYear, Pageable pageable);

    long countByAcademicYearAndStatus(String academicYear, Student.Status status);

    long countByAcademicYearAndFeeDefaulterTrue(String academicYear);

    // Tenant-scoped count for admission number generation
    long countByAcademicYear(String academicYear);

    @Query("SELECT DISTINCT s.className FROM Student s WHERE s.academicYear = :ay ORDER BY s.className")
    List<String> findDistinctClasses(@Param("ay") String academicYear);

    @Query("SELECT DISTINCT s.section FROM Student s WHERE s.className = :cn AND s.academicYear = :ay ORDER BY s.section")
    List<String> findDistinctSections(@Param("cn") String className, @Param("ay") String academicYear);

    @Modifying
    @Query("""
        UPDATE Student s SET
            s.totalFeesDue = :due,
            s.totalFeesPaid = :paid,
            s.totalFeesBalance = :balance,
            s.feeDefaulter = (:balance > 0)
        WHERE s.id = :id
    """)
    void updateFeeSummary(@Param("id") Long studentId,
                          @Param("due") BigDecimal due,
                          @Param("paid") BigDecimal paid,
                          @Param("balance") BigDecimal balance);
}
