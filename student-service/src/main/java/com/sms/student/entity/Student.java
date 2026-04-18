package com.sms.student.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "students",
    indexes = {
        @Index(name = "idx_admission", columnList = "admissionNumber"),
        @Index(name = "idx_class_section", columnList = "className,section"),
        @Index(name = "idx_academic_year", columnList = "academicYear")
    }
)
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String admissionNumber;

    // ── Personal Info ──────────────────────────────────
    @Column(nullable = false)
    private String firstName;

    private String middleName;

    @Column(nullable = false)
    private String lastName;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Column(unique = true)
    private String email;

    private String phone;
    private String address;
    private String city;
    private String pincode;

    // ── Academic Info ──────────────────────────────────
    @Column(nullable = false)
    private String className;       // e.g. "10"

    @Column(nullable = false)
    private String section;         // e.g. "A"

    @Column(nullable = false)
    private String academicYear;    // e.g. "2025-26"

    private String rollNumber;

    // ── Guardian Info ──────────────────────────────────
    private String guardianName;
    private String guardianPhone;
    private String guardianEmail;
    private String guardianRelation;
    private String guardianOccupation;

    // ── Fee-related fields (summary — maintained by fee-service events) ──
    @Column(precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalFeesDue = BigDecimal.ZERO;

    @Column(precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalFeesPaid = BigDecimal.ZERO;

    @Column(precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalFeesBalance = BigDecimal.ZERO;

    private boolean feeDefaulter = false;

    // ── Status ─────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Status status = Status.ACTIVE;

    private LocalDate admissionDate;
    private LocalDate leavingDate;
    private String leavingReason;

    // ── Audit ──────────────────────────────────────────
    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    // ── Computed ───────────────────────────────────────
    public String getFullName() {
        if (middleName != null && !middleName.isBlank())
            return firstName + " " + middleName + " " + lastName;
        return firstName + " " + lastName;
    }

    public enum Gender { MALE, FEMALE, OTHER }

    public enum Status { ACTIVE, INACTIVE, GRADUATED, TRANSFERRED, EXPELLED }
}
