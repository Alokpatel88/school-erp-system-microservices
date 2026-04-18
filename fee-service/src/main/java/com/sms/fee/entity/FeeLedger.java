package com.sms.fee.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * One fee ledger entry per student per fee-type per term.
 * Tracks complete payment lifecycle.
 */
@Entity
@Table(name = "fee_ledgers",
    indexes = {
        @Index(name = "idx_fl_student", columnList = "studentId"),
        @Index(name = "idx_fl_admission", columnList = "admissionNumber"),
        @Index(name = "idx_fl_status", columnList = "status"),
        @Index(name = "idx_fl_class_year", columnList = "className,academicYear")
    }
)
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FeeLedger {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Student reference ──────────────────────────────────
    @Column(nullable = false)
    private Long studentId;

    @Column(nullable = false)
    private String admissionNumber;

    @Column(nullable = false)
    private String studentName;

    @Column(nullable = false)
    private String className;

    @Column(nullable = false)
    private String section;

    @Column(nullable = false)
    private String academicYear;

    // ── Fee details ────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FeeStructure.FeeType feeType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FeeStructure.Frequency frequency;

    @Column(nullable = false)
    private String term;            // e.g. "APR-2025", "Q1-2025", "2025-26"

    private Integer month;          // 1-12 for monthly fees
    private Integer year;           // year e.g. 2025

    // ── Amounts ────────────────────────────────────────────
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal feeAmount;   // original amount from structure

    @Column(precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal concession = BigDecimal.ZERO;    // scholarship/discount

    @Column(precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal lateFine = BigDecimal.ZERO;      // penalty

    @Column(precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    // ── Computed: netPayable = feeAmount - concession + lateFine
    // ── Computed: balance = netPayable - paidAmount

    // ── Dates ──────────────────────────────────────────────
    @Column(nullable = false)
    private LocalDate dueDate;

    private LocalDate lastPaymentDate;

    // ── Status ─────────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    private String remarks;
    private String concessionReason;

    @CreatedDate @Column(updatable = false)
    private LocalDateTime createdAt;
    @LastModifiedDate
    private LocalDateTime updatedAt;

    // ── Computed helpers ───────────────────────────────────
    public BigDecimal getNetPayable() {
        return feeAmount.subtract(concession).add(lateFine);
    }

    public BigDecimal getBalance() {
        return getNetPayable().subtract(paidAmount);
    }

    public enum PaymentStatus {
        PENDING,    // due but not yet paid
        PARTIAL,    // partially paid
        PAID,       // fully paid
        OVERDUE,    // past due date, still pending
        WAIVED,     // fully waived (scholarship / principal decision)
        CANCELLED   // record cancelled
    }
}
