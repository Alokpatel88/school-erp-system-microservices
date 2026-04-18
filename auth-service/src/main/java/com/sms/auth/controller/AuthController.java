package com.sms.auth.controller;

import com.sms.auth.dto.AuthDto;
import com.sms.auth.entity.User;
import com.sms.auth.service.AuthService;
import com.sms.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Login, Register, Token management, User management")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ── Public endpoints ──────────────────────────────────────────────────

    @PostMapping("/login")
    @Operation(summary = "Login — returns JWT access + refresh tokens")
    public ResponseEntity<ApiResponse<AuthDto.TokenResponse>> login(
            @Valid @RequestBody AuthDto.LoginRequest request,
            HttpServletRequest httpRequest) {
        String ip = getClientIp(httpRequest);
        return ResponseEntity.ok(ApiResponse.success(authService.login(request, ip)));
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user account")
    public ResponseEntity<ApiResponse<AuthDto.TokenResponse>> register(
            @Valid @RequestBody AuthDto.RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registered successfully", authService.register(request)));
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Refresh access token using refresh token")
    public ResponseEntity<ApiResponse<AuthDto.TokenResponse>> refreshToken(
            @Valid @RequestBody AuthDto.RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.success(authService.refreshToken(request)));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Send password reset email")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody AuthDto.ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password reset link sent (if email exists)"));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using token from email")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody AuthDto.ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password reset successfully"));
    }

    @GetMapping("/verify-email")
    @Operation(summary = "Verify email address using token")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@RequestParam String token) {
        authService.verifyEmail(token);
        return ResponseEntity.ok(ApiResponse.success("Email verified successfully"));
    }

    @PostMapping("/validate-token")
    @Operation(summary = "Validate JWT token (used by other microservices)")
    public ResponseEntity<ApiResponse<AuthDto.TokenValidationResponse>> validateToken(
            @RequestParam String token) {
        return ResponseEntity.ok(ApiResponse.success(authService.validateToken(token)));
    }

    // ── Authenticated endpoints ───────────────────────────────────────────

    @GetMapping("/me")
    @Operation(summary = "Get current user info")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<ApiResponse<Map<String, Object>>> me(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "username", auth.getName(),
                "roles",    auth.getAuthorities().stream().map(Object::toString).toList()
        )));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout - revoke all refresh tokens")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestParam Long userId) {
        authService.logout(userId);
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully"));
    }

    @PatchMapping("/change-password")
    @Operation(summary = "Change password for logged-in user")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody AuthDto.ChangePasswordRequest request,
            Authentication auth) {
        authService.changePassword(auth.getName(), request);
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully"));
    }

    // ── Admin endpoints ───────────────────────────────────────────────────

    @GetMapping("/users")
    @Operation(summary = "List all users (SUPER_ADMIN)")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Page<AuthDto.UserResponse>>> getAllUsers(
            @RequestParam(defaultValue = "0")         int page,
            @RequestParam(defaultValue = "20")        int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc")      String dir) {
        Sort sort = dir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        return ResponseEntity.ok(ApiResponse.success(
                authService.getAllUsers(PageRequest.of(page, size, sort))));
    }

    @GetMapping("/users/search")
    @Operation(summary = "Search users by name/email/username")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Page<AuthDto.UserResponse>>> searchUsers(
            @RequestParam String q,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                authService.searchUsers(q, PageRequest.of(page, size))));
    }

    @GetMapping("/users/by-role")
    @Operation(summary = "Get users by role")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    public ResponseEntity<ApiResponse<Page<AuthDto.UserResponse>>> getUsersByRole(
            @RequestParam User.Role role,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                authService.getUsersByRole(role, PageRequest.of(page, size))));
    }

    @GetMapping("/users/by-school/{schoolId}")
    @Operation(summary = "Get users for a school")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    public ResponseEntity<ApiResponse<Page<AuthDto.UserResponse>>> getUsersBySchool(
            @PathVariable Long schoolId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                authService.getUsersBySchool(schoolId, PageRequest.of(page, size))));
    }

    @PostMapping("/admin/users")
    @Operation(summary = "Admin: Create a new user")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    public ResponseEntity<ApiResponse<AuthDto.UserResponse>> adminCreateUser(
            @Valid @RequestBody AuthDto.AdminCreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User created", authService.adminCreateUser(request)));
    }

    @PutMapping("/users/{id}")
    @Operation(summary = "Update user details")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    public ResponseEntity<ApiResponse<AuthDto.UserResponse>> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AuthDto.UpdateUserRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Updated", authService.updateUser(id, request)));
    }

    @PatchMapping("/users/{id}/deactivate")
    @Operation(summary = "Deactivate user account")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable Long id) {
        authService.deactivateUser(id);
        return ResponseEntity.ok(ApiResponse.success("User deactivated"));
    }

    @PatchMapping("/users/{id}/activate")
    @Operation(summary = "Activate user account")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> activate(@PathVariable Long id) {
        authService.activateUser(id);
        return ResponseEntity.ok(ApiResponse.success("User activated"));
    }

    @PatchMapping("/users/{id}/unlock")
    @Operation(summary = "Unlock locked user account")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> unlock(@PathVariable Long id) {
        authService.unlockUser(id);
        return ResponseEntity.ok(ApiResponse.success("User unlocked"));
    }

    @GetMapping("/users/stats")
    @Operation(summary = "User statistics")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Long>>> userStats() {
        return ResponseEntity.ok(ApiResponse.success(authService.getUserStats()));
    }

    // ── Utility ───────────────────────────────────────────────────────────
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank()) return ip.split(",")[0].trim();
        ip = request.getHeader("X-Real-IP");
        return ip != null ? ip : request.getRemoteAddr();
    }
}