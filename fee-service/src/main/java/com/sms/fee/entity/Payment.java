package com.sms.fee.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Individual payment transaction against a FeeLedger entry.
 * Multiple payments can be made against one FeeLedger (installments).
 */
@Entity
@Table(name = "payments",
    indexes = {
        @Index(name = "idx_pay_receipt", columnList = "receiptNumber"),
        @Index(name = "idx_pay_student", columnList = "studentId"),
        @Index(name = "idx_pay_date",    columnList = "paymentDate"),
        @Index(name = "idx_pay_ledger",  columnList = "feeLedgerId")
    }
)
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String receiptNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fee_ledger_id", nullable = false)
    private FeeLedger feeLedger;

    @Column(nullable = false)
    private Long studentId;

    @Column(nullable = false)
    private String admissionNumber;

    @Column(nullable = false)
    private String studentName;

    @Column(nullable = false)
    private String className;

    @Column(nullable = false)
    private String academicYear;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMode paymentMode;

    @Column(nullable = false)
    private LocalDate paymentDate;

    // ── Payment details (mode-specific) ───────────────────
    private String transactionId;   // UPI/Online
    private String chequeNumber;    // Cheque
    private String chequeDate;      // Cheque
    private String bankName;        // Cheque/NEFT
    private String utrNumber;       // NEFT/RTGS

    // ── Staff info ────────────────────────────────────────
    @Column(nullable = false)
    private String collectedBy;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.SUCCESS;

    private String remarks;
    private String cancelReason;
    private LocalDateTime cancelledAt;

    @CreatedDate @Column(updatable = false)
    private LocalDateTime createdAt;

    public enum PaymentMode {
        CASH, CHEQUE, UPI, ONLINE, NEFT, RTGS, DD, CARD
    }

    public enum PaymentStatus {
        SUCCESS, FAILED, CANCELLED, REFUNDED, BOUNCED
    }
}
