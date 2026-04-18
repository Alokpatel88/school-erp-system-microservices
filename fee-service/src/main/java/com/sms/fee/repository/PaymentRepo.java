package com.sms.fee.repository;
import com.sms.fee.entity.Payment;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query; import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal; import java.time.LocalDate; import java.util.List; import java.util.Optional;
@Repository
public interface PaymentRepo extends JpaRepository<Payment, Long> {
    List<Payment> findByStudentIdOrderByPaymentDateDesc(Long studentId);
    List<Payment> findByAdmissionNumberOrderByPaymentDateDesc(String admNo);
    List<Payment> findByFeeLedgerIdOrderByPaymentDateDesc(Long feeLedgerId);
    Optional<Payment> findByReceiptNumber(String receiptNumber);
    boolean existsByReceiptNumber(String receiptNumber);
    Page<Payment> findByStudentId(Long studentId, Pageable p);

    @Query("SELECT COALESCE(SUM(p.amount),0) FROM Payment p WHERE p.paymentDate = :date AND p.status = 'SUCCESS'")
    BigDecimal dailyCollection(@Param("date") LocalDate date);

    @Query("SELECT COALESCE(SUM(p.amount),0) FROM Payment p WHERE p.paymentDate BETWEEN :from AND :to AND p.status = 'SUCCESS'")
    BigDecimal collectionBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT MONTH(p.paymentDate), YEAR(p.paymentDate), COALESCE(SUM(p.amount),0) FROM Payment p WHERE p.academicYear = :ay AND p.status = 'SUCCESS' GROUP BY YEAR(p.paymentDate), MONTH(p.paymentDate) ORDER BY YEAR(p.paymentDate), MONTH(p.paymentDate)")
    List<Object[]> monthlyCollectionByYear(@Param("ay") String ay);

    @Query("SELECT p.paymentMode, COALESCE(SUM(p.amount),0) FROM Payment p WHERE p.academicYear = :ay AND p.status = 'SUCCESS' GROUP BY p.paymentMode")
    List<Object[]> collectionByMode(@Param("ay") String ay);
}
