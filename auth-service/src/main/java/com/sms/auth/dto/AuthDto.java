package com.sms.auth.dto;

import com.sms.auth.entity.User;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDateTime;

public class AuthDto {

	// ── Login ─────────────────────────────────────────────────────────────
	@Data
	public static class LoginRequest {
		@NotBlank(message = "Username or email is required")
		private String username;
		@NotBlank(message = "Password is required")
		private String password;
		private String deviceInfo;
	}

	// ── Register ──────────────────────────────────────────────────────────
	// FIX: min password = 8 chars (frontend must also use min 8)
	@Data
	public static class RegisterRequest {
		@NotBlank(message = "Username is required")
		@Size(min = 3, max = 50, message = "Username must be 3-50 characters")
		private String username;

		@NotBlank(message = "Email is required")
		@Email(message = "Invalid email address")
		private String email;

		@NotBlank(message = "Password is required")
		@Size(min = 8, message = "Password must be at least 8 characters")
		private String password;

		private String firstName;
		private String lastName;
		private String phone;
		private User.Role role;
		private Long schoolId;
		private String schoolCode;
	}

	// ── Token Response ────────────────────────────────────────────────────
	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class TokenResponse {
		private String accessToken;
		private String refreshToken;
		private String tokenType;
		private long expiresIn;
		private String username;
		private String email;
		private String fullName;
		private User.Role role;
		private Long schoolId;
		private String schoolCode;
		private Long entityId;
	}

	// ── Refresh Token ─────────────────────────────────────────────────────
	@Data
	public static class RefreshTokenRequest {
		@NotBlank
		private String refreshToken;
	}

	// ── Forgot / Reset Password ───────────────────────────────────────────
	@Data
	public static class ForgotPasswordRequest {
		@NotBlank
		@Email
		private String email;
	}

	@Data
	public static class ResetPasswordRequest {
		@NotBlank
		private String token;
		@NotBlank
		@Size(min = 8)
		private String newPassword;
	}

	// ── Change Password ───────────────────────────────────────────────────
	@Data
	public static class ChangePasswordRequest {
		@NotBlank
		private String currentPassword;
		@NotBlank
		@Size(min = 8)
		private String newPassword;
	}

	// ── Token Validation Response (used by other services / gateway) ──────
	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class TokenValidationResponse {
		private boolean valid;
		private String message; // error message when valid=false
		private String username;
		private String role; // String — caller does Role.valueOf() if needed
		private Long schoolId;
		private String schoolCode;
		private Long userId;
		private Long entityId;
	}

	// ── User Response ─────────────────────────────────────────────────────
	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class UserResponse {
		private Long id;
		private String username;
		private String email;
		private String firstName;
		private String lastName;
		private String fullName;
		private String phone;
		private User.Role role;
		private Long schoolId;
		private String schoolCode;
		private Long entityId;
		private boolean active;
		private boolean emailVerified;
		private boolean locked;
		private int failedLoginAttempts;
		private LocalDateTime lastLoginAt;
		private String lastLoginIp;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;
	}

	// ── Admin Create / Update ─────────────────────────────────────────────
	@Data
	public static class AdminCreateUserRequest {
		@NotBlank
		@Size(min = 3, max = 50)
		private String username;
		@NotBlank
		@Email
		private String email;
		@NotBlank
		@Size(min = 8)
		private String password;
		private String firstName;
		private String lastName;
		private String phone;
		@NotNull
		private User.Role role;
		private Long schoolId;
		private String schoolCode;
		private Long entityId;
	}

	@Data
	public static class UpdateUserRequest {
		private String firstName;
		private String lastName;
		private String phone;
		private String email;
		private User.Role role;
		private Long schoolId;
		private String schoolCode;
		private Long entityId; // was missing — caused getEntityId() compile error
		private Boolean active; // was missing — caused getActive() compile error
	}
}
