package com.sms.student.dto;

import com.sms.student.entity.Student;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class StudentDto {

    // ── Create / Update Request ──────────────────────────────────────────
    @Data
    public static class Request {
        @NotBlank(message = "First name is required")
        private String firstName;
        private String middleName;
        @NotBlank(message = "Last name is required")
        private String lastName;
        @NotNull(message = "Date of birth is required")
        @Past
        private LocalDate dateOfBirth;
        private Student.Gender gender;
        @Email
        private String email;
        private String phone;
        private String address;
        private String city;
        private String pincode;
        @NotBlank
        private String className;
        @NotBlank
        private String section;
        @NotBlank
        private String academicYear;
        private String rollNumber;
        private String guardianName;
        private String guardianPhone;
        private String guardianEmail;
        private String guardianRelation;
        private String guardianOccupation;
        private LocalDate admissionDate;
    }

    // ── Full Response ────────────────────────────────────────────────────
    @Data
    public static class Response {
        private Long id;
        private String admissionNumber;
        private String firstName;
        private String middleName;
        private String lastName;
        private String fullName;
        private LocalDate dateOfBirth;
        private Student.Gender gender;
        private String email;
        private String phone;
        private String address;
        private String city;
        private String pincode;
        private String className;
        private String section;
        private String academicYear;
        private String rollNumber;
        private String guardianName;
        private String guardianPhone;
        private String guardianEmail;
        private String guardianRelation;
        private String guardianOccupation;
        private BigDecimal totalFeesDue;
        private BigDecimal totalFeesPaid;
        private BigDecimal totalFeesBalance;
        private boolean feeDefaulter;
        private Student.Status status;
        private LocalDate admissionDate;
        private LocalDate leavingDate;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    // ── Summary (for lists) ──────────────────────────────────────────────
    @Data
    public static class Summary {
        private Long id;
        private String admissionNumber;
        private String fullName;
        private String className;
        private String section;
        private String academicYear;
        private String guardianPhone;
        private BigDecimal totalFeesDue;
        private BigDecimal totalFeesPaid;
        private BigDecimal totalFeesBalance;
        private boolean feeDefaulter;
        private Student.Status status;
    }

    // ── Fee Summary ──────────────────────────────────────────────────────
    @Data
    public static class FeeSummaryUpdate {
        private BigDecimal totalFeesDue;
        private BigDecimal totalFeesPaid;
        private BigDecimal totalFeesBalance;
    }

    // ── Stats ────────────────────────────────────────────────────────────
    @Data
    public static class Stats {
        private long totalStudents;
        private long activeStudents;
        private long inactiveStudents;
        private long graduated;
        private long transferred;
        private long feeDefaulters;
        private long cleared; // no balance
    }
}
