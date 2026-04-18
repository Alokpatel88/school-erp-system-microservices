package com.sms.school.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "notices",
    indexes = {
        @Index(name = "idx_notice_school", columnList = "schoolId"),
        @Index(name = "idx_notice_active", columnList = "active,expiryDate"),
        @Index(name = "idx_notice_type",   columnList = "type")
    }
)
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notice {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long schoolId;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private NoticeType type = NoticeType.GENERAL;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Audience audience = Audience.ALL;

    @Column(nullable = false)
    private LocalDate publishDate;

    private LocalDate expiryDate;

    private String attachmentUrl;

    @Builder.Default
    private boolean active = true;

    @Builder.Default
    private boolean showInTicker = true;  // show in landing-page notice ticker

    private Integer displayOrder;

    private String postedBy;

    @CreatedDate @Column(updatable = false)
    private LocalDateTime createdAt;

    public enum NoticeType { GENERAL, ACADEMIC, FEE, EXAM, HOLIDAY, SPORTS, CULTURAL, EMERGENCY }
    public enum Audience   { ALL, STUDENTS, PARENTS, TEACHERS, STAFF }
}
