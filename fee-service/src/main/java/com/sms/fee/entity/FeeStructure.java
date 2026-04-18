package com.sms.fee.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Defines fee categories per class per academic year.
 * e.g. Class 10 → Tuition ₹5000/month, Transport ₹800/month
 */
@Entity
@Table(name = "fee_structures",
    uniqueConstraints = @UniqueConstraint(columnNames = {"class_name","academic_year","fee_type","frequency"}))
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FeeStructure {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "class_name", nullable = false)
    private String className;

    @Column(nullable = false)
    private String academicYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_type", nullable = false)
    private FeeType feeType;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Frequency frequency = Frequency.ANNUAL;

    @Builder.Default
    private boolean active = true;

    private Integer installments; // how many installments (null = lump sum)
    private String notes;

    @CreatedDate @Column(updatable = false)
    private LocalDateTime createdAt;
    @LastModifiedDate
    private LocalDateTime updatedAt;

    public enum FeeType {
        TUITION, TRANSPORT, LIBRARY, LABORATORY, SPORTS,
        EXAMINATION, ADMISSION, DEVELOPMENT, HOSTEL, MISCELLANEOUS
    }

    public enum Frequency {
        MONTHLY, QUARTERLY, HALF_YEARLY, ANNUAL, ONE_TIME
    }
}
