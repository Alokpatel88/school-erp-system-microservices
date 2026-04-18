package com.sms.school.dto;

import com.sms.school.entity.School;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class SchoolDto {

    @Data
    public static class SchoolRequest {
        @NotBlank(message = "School code is required")
        @Size(min = 3, max = 30)
        private String code;

        @NotBlank(message = "School name is required")
        private String name;

        private String shortName;
        private String tagline;
        private String logoUrl;
        private String bannerUrl;
        private String faviconUrl;

        @NotBlank(message = "Address is required")
        private String address;
        private String address2;
        private String city;
        private String state;
        private String pincode;
        @Builder.Default private String country = "India";
        private String phone;
        private String alternatePhone;
        @Email private String email;
        private String website;

        private String affiliationBoard;
        private String affiliationNumber;
        private String udiseCode;
        private String registrationNumber;
        private LocalDate establishedYear;

        private String principalName;
        private String principalPhone;
        @Email private String principalEmail;
        private String chairmanName;
        private String trustName;

        private String primaryColor;
        private String secondaryColor;
        private String accentColor;
        private String fontFamily;

        private String currentAcademicYear;
        @Builder.Default private String academicYearStartMonth = "APRIL";
        @Min(1) @Max(7) private Integer workingDaysPerWeek;
        private String workingDays;
        private String schoolTimingStart;
        private String schoolTimingEnd;

        // Per-school database isolation (enterprise feature)
        private String  dbHost;
        @Min(1) @Max(65535) private Integer dbPort;
        private String  dbName;
        private String  dbUsername;
        private String  dbPassword;

        @Builder.Default private String currency       = "INR";
        @Builder.Default private String currencySymbol = "₹";
        private Integer lateFineGraceDays;
        private Double  lateFinePerDay;
        private String  admissionNumberPrefix;
        private String  admissionNumberFormat;

        private String facebookUrl;
        private String twitterUrl;
        private String youtubeUrl;
        private String instagramUrl;

        private School.SchoolType type;
        private School.SchoolCategory category;
        private School.SubscriptionPlan subscriptionPlan;
        private LocalDate subscriptionExpiresAt;
        private Integer maxStudents;
        private Integer maxTeachers;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SchoolResponse {
        private Long   id;
        private String code;
        private String name;
        private String shortName;
        private String tagline;
        private String logoUrl;
        private String bannerUrl;
        private String address;
        private String address2;
        private String city;
        private String state;
        private String pincode;
        private String country;
        private String phone;
        private String email;
        private String website;
        private String affiliationBoard;
        private String affiliationNumber;
        private String udiseCode;
        private String establishedYear;
        private String principalName;
        private String principalPhone;
        private String principalEmail;
        private String chairmanName;
        private String trustName;
        private String primaryColor;
        private String secondaryColor;
        private String accentColor;
        private String currentAcademicYear;
        private String academicYearStartMonth;
        private Integer workingDaysPerWeek;
        private String workingDays;
        private String schoolTimingStart;
        private String schoolTimingEnd;
        // DB config (password intentionally excluded)
        private String  dbHost;
        private Integer dbPort;
        private String  dbName;
        private String  dbUsername;
        private boolean hasCustomDb;
        private String currency;
        private String currencySymbol;
        private Integer lateFineGraceDays;
        private Double  lateFinePerDay;
        private String admissionNumberPrefix;
        private School.SchoolType type;
        private School.SchoolCategory category;
        private School.SubscriptionPlan subscriptionPlan;
        private String subscriptionExpiresAt;
        private Integer maxStudents;
        private Integer maxTeachers;
        private boolean active;
        private String createdAt;
        private String updatedAt;
        private Long createdByAdminId;
    }
}
