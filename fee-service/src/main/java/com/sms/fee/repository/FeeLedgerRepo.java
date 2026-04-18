package com.sms.fee.repository;
import com.sms.fee.entity.FeeLedger;
import com.sms.fee.entity.FeeLedger.PaymentStatus;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query; import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List;
@Repository
public interface FeeLedgerRepo extends JpaRepository<FeeLedger, Long> {
    List<FeeLedger> findByStudentIdOrderByDueDateDesc(Long studentId);
    List<FeeLedger> findByAdmissionNumberOrderByDueDateDesc(String admissionNumber);
    List<FeeLedger> findByStudentIdAndAcademicYear(Long studentId, String ay);
    Page<FeeLedger> findByClassNameAndAcademicYear(String cn, String ay, Pageable p);
    Page<FeeLedger> findByClassNameAndSectionAndAcademicYear(String cn, String sec, String ay, Pageable p);
    Page<FeeLedger> findByStatus(PaymentStatus status, Pageable p);
    Page<FeeLedger> findByClassNameAndAcademicYearAndStatus(String cn, String ay, PaymentStatus status, Pageable p);
    List<FeeLedger> findByDueDateBeforeAndStatusIn(LocalDate date, List<PaymentStatus> statuses);

    @Query("SELECT f FROM FeeLedger f WHERE (LOWER(f.studentName) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(f.admissionNumber) LIKE LOWER(CONCAT('%',:q,'%'))) AND f.academicYear = :ay")
    Page<FeeLedger> search(@Param("q") String q, @Param("ay") String ay, Pageable p);

    @Query("SELECT COALESCE(SUM(f.paidAmount),0) FROM FeeLedger f WHERE f.studentId = :sid AND f.academicYear = :ay")
    BigDecimal totalPaidByStudentAndYear(@Param("sid") Long sid, @Param("ay") String ay);

    @Query("SELECT COALESCE(SUM(f.feeAmount - f.concession + f.lateFine - f.paidAmount),0) FROM FeeLedger f WHERE f.studentId = :sid AND f.status NOT IN ('PAID','WAIVED','CANCELLED')")
    BigDecimal totalBalanceByStudent(@Param("sid") Long sid);

    @Query("SELECT COALESCE(SUM(f.feeAmount - f.concession + f.lateFine),0) FROM FeeLedger f WHERE f.studentId = :sid AND f.academicYear = :ay")
    BigDecimal totalDueByStudentAndYear(@Param("sid") Long sid, @Param("ay") String ay);

    @Query("SELECT COALESCE(SUM(f.paidAmount),0) FROM FeeLedger f WHERE f.academicYear = :ay")
    BigDecimal totalCollectedByYear(@Param("ay") String ay);

    @Query("SELECT COALESCE(SUM(f.feeAmount - f.concession + f.lateFine - f.paidAmount),0) FROM FeeLedger f WHERE f.academicYear = :ay AND f.status NOT IN ('PAID','WAIVED','CANCELLED')")
    BigDecimal totalPendingByYear(@Param("ay") String ay);

    @Query("SELECT COALESCE(SUM(f.feeAmount - f.concession + f.lateFine),0) FROM FeeLedger f WHERE f.academicYear = :ay")
    BigDecimal totalFeesByYear(@Param("ay") String ay);

    @Query("SELECT COALESCE(SUM(f.feeAmount - f.concession + f.lateFine),0) FROM FeeLedger f WHERE f.className = :cn AND f.academicYear = :ay")
    BigDecimal totalFeesByClass(@Param("cn") String cn, @Param("ay") String ay);

    @Query("SELECT COALESCE(SUM(f.paidAmount),0) FROM FeeLedger f WHERE f.className = :cn AND f.academicYear = :ay")
    BigDecimal totalCollectedByClass(@Param("cn") String cn, @Param("ay") String ay);

    long countByAcademicYearAndStatus(String ay, PaymentStatus status);
    long countByClassNameAndAcademicYearAndStatus(String cn, String ay, PaymentStatus status);

    @Query("SELECT COALESCE(SUM(f.concession),0) FROM FeeLedger f WHERE f.academicYear = :ay")
    BigDecimal totalConcessionByYear(@Param("ay") String ay);

    @Query("SELECT COALESCE(SUM(f.lateFine),0) FROM FeeLedger f WHERE f.academicYear = :ay")
    BigDecimal totalLateFineByYear(@Param("ay") String ay);

}