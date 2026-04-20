package com.sms.auth.service;

import com.sms.auth.config.JwtUtil;
import com.sms.auth.dto.AuthDto;
import com.sms.auth.entity.RefreshToken;
import com.sms.auth.entity.User;
import com.sms.auth.repository.RefreshTokenRepository;
import com.sms.auth.repository.UserRepository;
import com.sms.common.exception.BusinessException;
import com.sms.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

	private static final int MAX_FAILED_ATTEMPTS = 5;
	private static final int LOCK_DURATION_MINUTES = 30;

	private final UserRepository userRepo;
	private final RefreshTokenRepository refreshTokenRepo;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;

	// ── Register ──────────────────────────────────────────────────────────
	@Transactional
	public AuthDto.TokenResponse register(AuthDto.RegisterRequest req) {
		if (userRepo.existsByUsername(req.getUsername()))
			throw new BusinessException("Username '" + req.getUsername() + "' is already taken", "USERNAME_EXISTS");
		if (userRepo.existsByEmail(req.getEmail()))
			throw new BusinessException("Email '" + req.getEmail() + "' is already registered", "EMAIL_EXISTS");

		User.Role role = req.getRole() != null ? req.getRole() : User.Role.PARENT;

		User user = User.builder().username(req.getUsername()).email(req.getEmail())
				.password(passwordEncoder.encode(req.getPassword())).firstName(req.getFirstName())
				.lastName(req.getLastName()).phone(req.getPhone()).role(role).schoolId(req.getSchoolId())
				.schoolCode(req.getSchoolCode()).active(true).emailVerified(false)
				.emailVerificationToken(UUID.randomUUID().toString())
				.emailVerificationTokenExpiry(LocalDateTime.now().plusHours(24)).build();

		userRepo.save(user);
		log.info("New user registered: {} [{}]", user.getUsername(), user.getRole());

		// TODO: Send verification email via notification-service

		return buildTokenResponse(user);
	}

	// ── Login ─────────────────────────────────────────────────────────────
	@Transactional
	public AuthDto.TokenResponse login(AuthDto.LoginRequest req, String ipAddress) {
		User user = userRepo.findByUsernameOrEmail(req.getUsername(), req.getUsername())
				.orElseThrow(() -> new BusinessException("Invalid credentials", "INVALID_CREDENTIALS"));

		if (!user.isActive())
			throw new BusinessException("Account is deactivated. Contact admin.", "ACCOUNT_INACTIVE");

		if (user.isLocked())
			throw new BusinessException(
					"Account locked due to too many failed attempts. Try again after " + user.getLockedUntil(),
					"ACCOUNT_LOCKED");

		if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
			handleFailedLogin(user);
			throw new BusinessException("Invalid credentials", "INVALID_CREDENTIALS");
		}

		// Successful login - reset failed attempts
		userRepo.resetFailedAttempts(user.getId());
		userRepo.updateLastLogin(user.getId(), LocalDateTime.now(), ipAddress);

		log.info("User logged in: {} [{}] from {}", user.getUsername(), user.getRole(), ipAddress);
		return buildTokenResponse(user);
	}

	// ── Refresh Token ─────────────────────────────────────────────────────
	@Transactional
	public AuthDto.TokenResponse refreshToken(AuthDto.RefreshTokenRequest req) {
		RefreshToken rt = refreshTokenRepo.findByToken(req.getRefreshToken())
				.orElseThrow(() -> new BusinessException("Refresh token not found", "INVALID_REFRESH_TOKEN"));

		if (!rt.isValid())
			throw new BusinessException("Refresh token expired or revoked", "REFRESH_TOKEN_EXPIRED");

		User user = userRepo.findByUsername(rt.getUsername())
				.orElseThrow(() -> new BusinessException("User not found", "USER_NOT_FOUND"));

		if (!user.isActive())
			throw new BusinessException("Account is deactivated", "ACCOUNT_INACTIVE");

		// Revoke old refresh token (rotation)
		rt.setRevoked(true);
		refreshTokenRepo.save(rt);

		log.info("Token refreshed for user: {}", user.getUsername());
		return buildTokenResponse(user);
	}

	// ── Logout ────────────────────────────────────────────────────────────
	@Transactional
	public void logout(Long userId) {
		refreshTokenRepo.revokeAllByUserId(userId);
		log.info("User {} logged out - all refresh tokens revoked", userId);
	}

	// ── Change Password ───────────────────────────────────────────────────
	@Transactional
	public void changePassword(String username, AuthDto.ChangePasswordRequest req) {
		User user = userRepo.findByUsername(username)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPassword()))
			throw new BusinessException("Current password is incorrect", "WRONG_PASSWORD");

		user.setPassword(passwordEncoder.encode(req.getNewPassword()));
		userRepo.save(user);

		// Revoke all refresh tokens (force re-login everywhere)
		refreshTokenRepo.revokeAllByUserId(user.getId());
		log.info("Password changed for user: {}", username);
	}

	// ── Forgot Password ───────────────────────────────────────────────────
	@Transactional
	public void forgotPassword(AuthDto.ForgotPasswordRequest req) {
		userRepo.findByEmail(req.getEmail()).ifPresent(user -> {
			user.setPasswordResetToken(UUID.randomUUID().toString());
			user.setPasswordResetTokenExpiry(LocalDateTime.now().plusHours(2));
			userRepo.save(user);
			// TODO: Send password reset email via notification-service
			log.info("Password reset token generated for: {}", user.getEmail());
		});
		// Always return success (don't reveal if email exists)
	}

	// ── Reset Password ────────────────────────────────────────────────────
	@Transactional
	public void resetPassword(AuthDto.ResetPasswordRequest req) {
		User user = userRepo.findByPasswordResetToken(req.getToken())
				.orElseThrow(() -> new BusinessException("Invalid or expired reset token", "INVALID_RESET_TOKEN"));

		if (user.getPasswordResetTokenExpiry() == null
				|| LocalDateTime.now().isAfter(user.getPasswordResetTokenExpiry()))
			throw new BusinessException("Reset token has expired", "RESET_TOKEN_EXPIRED");

		user.setPassword(passwordEncoder.encode(req.getNewPassword()));
		user.setPasswordResetToken(null);
		user.setPasswordResetTokenExpiry(null);
		user.setFailedLoginAttempts(0);
		user.setLockedUntil(null);
		userRepo.save(user);

		refreshTokenRepo.revokeAllByUserId(user.getId());
		log.info("Password reset for user: {}", user.getUsername());
	}

	// ── Verify Email ──────────────────────────────────────────────────────
	@Transactional
	public void verifyEmail(String token) {
		User user = userRepo.findByEmailVerificationToken(token)
				.orElseThrow(() -> new BusinessException("Invalid verification token", "INVALID_TOKEN"));

		if (user.getEmailVerificationTokenExpiry() != null
				&& LocalDateTime.now().isAfter(user.getEmailVerificationTokenExpiry()))
			throw new BusinessException("Verification token has expired", "TOKEN_EXPIRED");

		user.setEmailVerified(true);
		user.setEmailVerificationToken(null);
		user.setEmailVerificationTokenExpiry(null);
		userRepo.save(user);
		log.info("Email verified for user: {}", user.getUsername());
	}

	// ── Validate Token (inter-service) ────────────────────────────────────
	public AuthDto.TokenValidationResponse validateToken(String token) {
		try {
			if (!jwtUtil.isValid(token))
				return AuthDto.TokenValidationResponse.builder().valid(false).message("Invalid token").build();

			return AuthDto.TokenValidationResponse.builder().valid(true).username(jwtUtil.extractUsername(token))
					.role(jwtUtil.extractRole(token)) // String — DTO field is now String
					.schoolId(jwtUtil.extractSchoolId(token)).entityId(jwtUtil.extractEntityId(token)).build();
		} catch (Exception e) {
			return AuthDto.TokenValidationResponse.builder().valid(false).message(e.getMessage()).build();
		}
	}

	// ── Admin: Get all users ──────────────────────────────────────────────
	@Transactional(readOnly = true)
	public Page<AuthDto.UserResponse> getAllUsers(Pageable pageable) {
		return userRepo.findAll(pageable).map(this::toUserResponse);
	}

	@Transactional(readOnly = true)
	public Page<AuthDto.UserResponse> searchUsers(String q, Pageable pageable) {
		return userRepo.search(q, pageable).map(this::toUserResponse);
	}

	@Transactional(readOnly = true)
	public Page<AuthDto.UserResponse> getUsersByRole(User.Role role, Pageable pageable) {
		return userRepo.findByRole(role, pageable).map(this::toUserResponse);
	}

	@Transactional(readOnly = true)
	public Page<AuthDto.UserResponse> getUsersBySchool(Long schoolId, Pageable pageable) {
		return userRepo.findBySchoolId(schoolId, pageable).map(this::toUserResponse);
	}

	// ── Admin: Create user ────────────────────────────────────────────────
	@Transactional
	public AuthDto.UserResponse adminCreateUser(AuthDto.AdminCreateUserRequest req) {
		if (userRepo.existsByUsername(req.getUsername()))
			throw new BusinessException("Username already taken", "USERNAME_EXISTS");
		if (userRepo.existsByEmail(req.getEmail()))
			throw new BusinessException("Email already registered", "EMAIL_EXISTS");

		User user = User.builder().username(req.getUsername()).email(req.getEmail())
				.password(passwordEncoder.encode(req.getPassword())).firstName(req.getFirstName())
				.lastName(req.getLastName()).phone(req.getPhone()).role(req.getRole()).schoolId(req.getSchoolId())
				.schoolCode(req.getSchoolCode()).entityId(req.getEntityId()).active(true).emailVerified(true) // Admin-created
																												// users
																												// skip
																												// email
																												// verification
				.build();

		User saved = userRepo.save(user);
		log.info("Admin created user: {} [{}]", saved.getUsername(), saved.getRole());
		return toUserResponse(saved);
	}

	// ── Admin: Update user ────────────────────────────────────────────────
	@Transactional
	public AuthDto.UserResponse updateUser(Long id, AuthDto.UpdateUserRequest req) {
		User user = userRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

		if (req.getFirstName() != null)
			user.setFirstName(req.getFirstName());
		if (req.getLastName() != null)
			user.setLastName(req.getLastName());
		if (req.getPhone() != null)
			user.setPhone(req.getPhone());
		if (req.getEmail() != null && !req.getEmail().equals(user.getEmail())) {
			if (userRepo.existsByEmail(req.getEmail()))
				throw new BusinessException("Email already in use", "EMAIL_EXISTS");
			user.setEmail(req.getEmail());
			user.setEmailVerified(false);
		}
		if (req.getRole() != null)
			user.setRole(req.getRole());
		if (req.getSchoolId() != null)
			user.setSchoolId(req.getSchoolId());
		if (req.getSchoolCode() != null)
			user.setSchoolCode(req.getSchoolCode());
		if (req.getEntityId() != null)
			user.setEntityId(req.getEntityId());
		if (req.getActive() != null)
			user.setActive(req.getActive());

		return toUserResponse(userRepo.save(user));
	}

	// ── Admin: Deactivate ─────────────────────────────────────────────────
	@Transactional
	public void deactivateUser(Long id) {
		User user = userRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
		user.setActive(false);
		userRepo.save(user);
		refreshTokenRepo.revokeAllByUserId(id);
		log.info("User deactivated: {}", user.getUsername());
	}

	// ── Admin: Activate ───────────────────────────────────────────────────
	@Transactional
	public void activateUser(Long id) {
		User user = userRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
		user.setActive(true);
		user.setFailedLoginAttempts(0);
		user.setLockedUntil(null);
		userRepo.save(user);
		log.info("User activated: {}", user.getUsername());
	}

	// ── Admin: Unlock ─────────────────────────────────────────────────────
	@Transactional
	public void unlockUser(Long id) {
		User user = userRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
		user.setLockedUntil(null);
		user.setFailedLoginAttempts(0);
		userRepo.save(user);
		log.info("User unlocked: {}", user.getUsername());
	}

	// ── Stats ─────────────────────────────────────────────────────────────
	@Transactional(readOnly = true)
	public java.util.Map<String, Long> getUserStats() {
		return java.util.Map.of("total", userRepo.count(), "active", userRepo.countByActive(true), "inactive",
				userRepo.countByActive(false), "superAdmins", userRepo.countByRole(User.Role.SUPER_ADMIN),
				"schoolAdmins", userRepo.countByRole(User.Role.SCHOOL_ADMIN), "teachers",
				userRepo.countByRole(User.Role.TEACHER), "students", userRepo.countByRole(User.Role.STUDENT), "parents",
				userRepo.countByRole(User.Role.PARENT));
	}

	// ── Helpers ───────────────────────────────────────────────────────────
	private void handleFailedLogin(User user) {
		int attempts = user.getFailedLoginAttempts() + 1;
		if (attempts >= MAX_FAILED_ATTEMPTS) {
			user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_DURATION_MINUTES));
			user.setFailedLoginAttempts(attempts);
			userRepo.save(user);
			log.warn("Account locked for user: {} after {} failed attempts", user.getUsername(), attempts);
			throw new BusinessException("Account locked for " + LOCK_DURATION_MINUTES + " minutes", "ACCOUNT_LOCKED");
		}
		user.setFailedLoginAttempts(attempts);
		userRepo.save(user);
	}

	private AuthDto.TokenResponse buildTokenResponse(User user) {
		String accessToken = jwtUtil.generateAccessToken(user.getUsername(), user.getRole().name(), user.getSchoolId(),
				user.getEntityId());
		String refreshToken = jwtUtil.generateRefreshToken(user.getUsername());

		// Persist refresh token
		RefreshToken rt = RefreshToken.builder().token(refreshToken).userId(user.getId()).username(user.getUsername())
				.expiresAt(LocalDateTime.now().plusSeconds(jwtUtil.getRefreshExpirationMs() / 1000)).revoked(false)
				.build();
		refreshTokenRepo.save(rt);

		return AuthDto.TokenResponse.builder().accessToken(accessToken).refreshToken(refreshToken).tokenType("Bearer")
				.expiresIn(jwtUtil.getExpirationMs() / 1000).username(user.getUsername()).email(user.getEmail())
				.fullName(user.getFullName()).role(user.getRole()).schoolId(user.getSchoolId())
				.schoolCode(user.getSchoolCode()).entityId(user.getEntityId()).build();
	}

	private AuthDto.UserResponse toUserResponse(User u) {
		return AuthDto.UserResponse.builder().id(u.getId()).username(u.getUsername()).email(u.getEmail())
				.firstName(u.getFirstName()).lastName(u.getLastName()).fullName(u.getFullName()).phone(u.getPhone())
				.role(u.getRole()).schoolId(u.getSchoolId()).schoolCode(u.getSchoolCode()).entityId(u.getEntityId())
				.active(u.isActive()).emailVerified(u.isEmailVerified()).locked(u.isLocked())
				.failedLoginAttempts(u.getFailedLoginAttempts()).lastLoginAt(u.getLastLoginAt())
				.lastLoginIp(u.getLastLoginIp()).createdAt(u.getCreatedAt()).updatedAt(u.getUpdatedAt()).build();
	}
}
