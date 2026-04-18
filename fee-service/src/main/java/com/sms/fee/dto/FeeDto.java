package com.sms.fee.dto;

import com.sms.fee.entity.FeeLedger.PaymentStatus;
import com.sms.fee.entity.FeeStructure;
import com.sms.fee.entity.Payment;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class FeeDto {

    // ── Fee Structure ─────────────────────────────────────────────────────
    @Data
    public static class StructureRequest {
        @NotBlank private String className;
        @NotBlank private String academicYear;
        @NotNull  private FeeStructure.FeeType feeType;
        @NotNull @DecimalMin("0.01") private BigDecimal amount;
        @NotBlank private String description;
        private FeeStructure.Frequency frequency;
        private Integer installments;
        private String notes;
    }

    @Data
    public static class StructureResponse {
        private Long id;
        private String className;
        private String academicYear;
        private FeeStructure.FeeType feeType;
        private BigDecimal amount;
        private String description;
        private FeeStructure.Frequency frequency;
        private Integer installments;
        private boolean active;
        private String notes;
        private LocalDateTime createdAt;
    }

    // ── Fee Ledger (Fee Record) ───────────────────────────────────────────
    @Data
    public static class LedgerRequest {
        @NotNull  private Long studentId;
        @NotBlank private String admissionNumber;
        @NotBlank private String studentName;
        @NotBlank private String className;
        @NotBlank private String section;
        @NotBlank private String academicYear;
        @NotNull  private FeeStructure.FeeType feeType;
        @NotNull  private FeeStructure.Frequency frequency;
        @NotBlank private String term;
        private Integer month;
        private Integer year;
        @NotNull @DecimalMin("0.01") private BigDecimal feeAmount;
        private BigDecimal concession;
        private BigDecimal lateFine;
        @NotNull private LocalDate dueDate;
        private String remarks;
        private String concessionReason;
    }

    @Data
    public static class LedgerResponse {
        private Long id;
        private Long studentId;
        private String admissionNumber;
        private String studentName;
        private String className;
        private String section;
        private String academicYear;
        private FeeStructure.FeeType feeType;
        private FeeStructure.Frequency frequency;
        private String term;
        private Integer month;
        private Integer year;
        private BigDecimal feeAmount;
        private BigDecimal concession;
        private BigDecimal lateFine;
        private BigDecimal netPayable;
        private BigDecimal paidAmount;
        private BigDecimal balance;
        private LocalDate dueDate;
        private LocalDate lastPaymentDate;
        private PaymentStatus status;
        private String remarks;
        private String concessionReason;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private List<PaymentResponse> payments; // included in detail view
    }

    @Data
    public static class LedgerSummary {
        private Long id;
        private String admissionNumber;
        private String studentName;
        private String className;
        private String section;
        private FeeStructure.FeeType feeType;
        private String term;
        private BigDecimal feeAmount;
        private BigDecimal netPayable;
        private BigDecimal paidAmount;
        private BigDecimal balance;
        private LocalDate dueDate;
        private PaymentStatus status;
    }

    // ── Payment ───────────────────────────────────────────────────────────
    @Data
    public static class PaymentRequest {
        @NotNull  private Long feeLedgerId;
        @NotNull @DecimalMin("0.01") private BigDecimal amount;
        @NotNull  private Payment.PaymentMode paymentMode;
        @NotNull  private LocalDate paymentDate;
        private String transactionId;
        private String chequeNumber;
        private String chequeDate;
        private String bankName;
        private String utrNumber;
        private String remarks;
    }

    @Data
    public static class PaymentResponse {
        private Long id;
        private String receiptNumber;
        private Long feeLedgerId;
        private Long studentId;
        private String admissionNumber;
        private String studentName;
        private String className;
        private String academicYear;
        private BigDecimal amount;
        private Payment.PaymentMode paymentMode;
        private LocalDate paymentDate;
        private String transactionId;
        private String chequeNumber;
        private String bankName;
        private String utrNumber;
        private String collectedBy;
        private Payment.PaymentStatus status;
        private String remarks;
        private LocalDateTime createdAt;
    }

    // ── Student Fee Profile (all fees for one student) ────────────────────
    @Data
    public static class StudentFeeProfile {
        private Long studentId;
        private String admissionNumber;
        private String studentName;
        private String className;
        private String section;
        private String academicYear;
        // Totals
        private BigDecimal totalFeesDue;
        private BigDecimal totalPaid;
        private BigDecimal totalBalance;
        private BigDecimal totalConcession;
        private BigDecimal totalLateFine;
        // Counts
        private int totalRecords;
        private int paidCount;
        private int pendingCount;
        private int overdueCount;
        private int partialCount;
        // Records
        private List<LedgerResponse> ledgers;
    }

    // ── Assign fees to a student from structure ───────────────────────────
    @Data
    public static class AssignFeesRequest {
        @NotNull  private Long studentId;
        @NotBlank private String admissionNumber;
        @NotBlank private String studentName;
        @NotBlank private String className;
        @NotBlank private String section;
        @NotBlank private String academicYear;
        private LocalDate startDueDate;   // first due date
        private boolean generateMonthly;  // generate monthly entries
        private Integer fromMonth;        // start month (1-12)
        private Integer toMonth;          // end month (1-12)
        private Integer forYear;          // year e.g. 2025
    }

    // ── Bulk assign (whole class) ─────────────────────────────────────────
    @Data
    public static class BulkAssignRequest {
        @NotBlank private String className;
        @NotBlank private String section;
        @NotBlank private String academicYear;
        private LocalDate startDueDate;
        private boolean generateMonthly;
        private Integer fromMonth;
        private Integer toMonth;
        private Integer forYear;
    }

    // ── Stats ─────────────────────────────────────────────────────────────
    @Data
    public static class FeeStats {
        private String academicYear;
        private BigDecimal totalFees;
        private BigDecimal totalCollected;
        private BigDecimal totalPending;
        private BigDecimal totalConcession;
        private BigDecimal totalLateFine;
        private long totalLedgers;
        private long paidCount;
        private long pendingCount;
        private long overdueCount;
        private long partialCount;
        private long waivedCount;
        private double collectionPercent;
    }

    // ── Monthly Report ────────────────────────────────────────────────────
    @Data
    public static class MonthlyReport {
        private String academicYear;
        private List<MonthlyData> months;
        private BigDecimal totalAnnual;
    }

    @Data
    public static class MonthlyData {
        private int month;
        private int year;
        private String monthName;
        private BigDecimal collected;
        private BigDecimal target;
    }

    // ── Class-wise Report ─────────────────────────────────────────────────
    @Data
    public static class ClassWiseReport {
        private String className;
        private String academicYear;
        private BigDecimal totalFees;
        private BigDecimal collected;
        private BigDecimal pending;
        private long paidStudents;
        private long pendingStudents;
        private long overdueStudents;
        private double collectionPercent;
    }

    // ── Concession / Waive ────────────────────────────────────────────────
    @Data
    public static class ConcessionRequest {
        @NotNull @DecimalMin("0") private BigDecimal amount;
        @NotBlank private String reason;
    }

    // ── Fine ──────────────────────────────────────────────────────────────
    @Data
    public static class FineRequest {
        @NotNull @DecimalMin("0.01") private BigDecimal amount;
        private String reason;
    }
}
