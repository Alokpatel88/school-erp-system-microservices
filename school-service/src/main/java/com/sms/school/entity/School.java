package com.sms.school.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "schools")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class School {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;               // e.g. "LFPS-DELHI"

    @Column(nullable = false)
    private String name;

    private String shortName;
    private String tagline;
    private String logoUrl;
    private String bannerUrl;
    private String faviconUrl;

    // ── Contact ───────────────────────────────────────────────────
    @Column(nullable = false)
    private String address;
    private String address2;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private String phone;
    private String alternatePhone;
    private String email;
    private String website;

    // ── Affiliation / Legal ───────────────────────────────────────
    private String affiliationBoard;
    private String affiliationNumber;
    private String udiseCode;
    private String registrationNumber;
    private LocalDate establishedYear;

    // ── Leadership ────────────────────────────────────────────────
    private String principalName;
    private String principalPhone;
    private String principalEmail;
    private String chairmanName;
    private String trustName;

    // ── Branding / Theme ─────────────────────────────────────────
    private String primaryColor;
    private String secondaryColor;
    private String accentColor;
    private String fontFamily;

    // ── Academic Configuration ────────────────────────────────────
    private String currentAcademicYear;
    private String academicYearStartMonth;
    private Integer workingDaysPerWeek;
    private String workingDays;
    private String schoolTimingStart;
    private String schoolTimingEnd;

    // ── Fee Configuration ─────────────────────────────────────────
    private String currency;
    private String currencySymbol;
    private Integer lateFineGraceDays;
    private Double lateFinePerDay;

    // ── Admission ─────────────────────────────────────────────────
    private String admissionNumberPrefix;
    private String admissionNumberFormat;

    // ── Social Media ─────────────────────────────────────────────
    private String facebookUrl;
    private String twitterUrl;
    private String youtubeUrl;
    private String instagramUrl;

    // ═══════════════════════════════════════════════════════════════
    // ENTERPRISE: Per-School Database Configuration
    // Each school can have its own isolated database.
    // When set, student/fee services use this DB for the school.
    // Leave null to use shared database.
    // ═══════════════════════════════════════════════════════════════
    @Column(name = "db_host")
    private String dbHost;

    @Column(name = "db_port")
    private Integer dbPort;

    @Column(name = "db_name")
    private String dbName;

    @Column(name = "db_username")
    private String dbUsername;

    @Column(name = "db_password")  // encrypt in production!
    private String dbPassword;

    // ── Subscription / SaaS Plan ──────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SubscriptionPlan subscriptionPlan = SubscriptionPlan.BASIC;

    private LocalDate subscriptionExpiresAt;
    private Integer maxStudents;
    private Integer maxTeachers;

    // ── Status ────────────────────────────────────────────────────
    @Builder.Default private boolean active = true;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SchoolType type = SchoolType.CO_ED;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SchoolCategory category = SchoolCategory.PRIVATE;

    // ── Audit ─────────────────────────────────────────────────────
    @CreatedDate  @Column(updatable = false) private LocalDateTime createdAt;
    @LastModifiedDate                        private LocalDateTime updatedAt;
    private Long createdByAdminId;

    public enum SchoolType     { BOYS, GIRLS, CO_ED }
    public enum SchoolCategory { GOVERNMENT, PRIVATE, AIDED, CENTRAL }
    public enum SubscriptionPlan { BASIC, STANDARD, PREMIUM, ENTERPRISE }
}
