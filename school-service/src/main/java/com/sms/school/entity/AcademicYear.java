package com.sms.school.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "academic_years",
    uniqueConstraints = @UniqueConstraint(columnNames = {"schoolId", "yearLabel"})
)
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AcademicYear {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long schoolId;

    @Column(nullable = false, length = 10)
    private String yearLabel;    // e.g. "2025-26"

    @Column(nullable = false)
    private LocalDate startDate; // e.g. 2025-04-01

    @Column(nullable = false)
    private LocalDate endDate;   // e.g. 2026-03-31

    @Builder.Default
    private boolean current = false;

    @Builder.Default
    private boolean active = true;

    private String description;

    @CreatedDate @Column(updatable = false)
    private LocalDateTime createdAt;
}
