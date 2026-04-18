package com.sms.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "users", indexes = { @Index(name = "idx_user_username", columnList = "username"),
		@Index(name = "idx_user_email", columnList = "email"), @Index(name = "idx_user_role", columnList = "role"),
		@Index(name = "idx_user_school", columnList = "schoolId") })
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 50)
	private String username;

	@Column(nullable = false, unique = true, length = 120)
	private String email;

	@Column(nullable = false)
	private String password;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Role role;

	// ── Profile ─────────────────────────────────────────────
	private String firstName;
	private String lastName;
	private String phone;
	private String profilePicture;

	// ── Multi-school support ──────────────────────────────────
	private Long schoolId; // which school this user belongs to
	private String schoolCode; // e.g. "LFPS-DELHI"

	// ── Linked entity reference ───────────────────────────────
	// For STUDENT role → studentId; TEACHER role → teacherId etc.
	private Long entityId;

	// ── Status & Security ────────────────────────────────────
	@Builder.Default
	private boolean active = true;

	@Builder.Default
	private boolean emailVerified = false;

	private String emailVerificationToken;
	private LocalDateTime emailVerificationTokenExpiry;

	private String passwordResetToken;
	private LocalDateTime passwordResetTokenExpiry;

	// Track failed login attempts for account lockout
	@Builder.Default
	private int failedLoginAttempts = 0;

	private LocalDateTime lockedUntil;

	// Track last login
	private LocalDateTime lastLoginAt;
	private String lastLoginIp;

	// ── Audit ────────────────────────────────────────────────
	@CreatedDate
	@Column(updatable = false)
	private LocalDateTime createdAt;

	@LastModifiedDate
	private LocalDateTime updatedAt;

	private String createdBy;

	// ── Helpers ───────────────────────────────────────────────
	public String getFullName() {
		if (firstName != null && lastName != null)
			return firstName + " " + lastName;
		if (firstName != null)
			return firstName;
		return username;
	}

	public boolean isLocked() {
		return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
	}

	public enum Role {
		SUPER_ADMIN, SCHOOL_ADMIN, TEACHER, STUDENT, PARENT, ACCOUNTANT, // Can manage fees
		LIBRARIAN, RECEPTIONIST
	}
}
