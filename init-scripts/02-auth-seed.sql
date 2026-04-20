-- ══════════════════════════════════════════════════════════════════════════
--  SMS-ERP Auth Seed — sms_authDB
--  Run AFTER auth-service starts (tables ban jaane ke baad)
--  psql -U postgres -d sms_authDB -f init-scripts/02-auth-seed.sql
--  Password sab ka: Admin@1234
-- ══════════════════════════════════════════════════════════════════════════

-- ── 1. SUPER ADMIN ────────────────────────────────────────────────────────
INSERT INTO users (
    username, email, password, role,
    firstName, lastName, phone, profilePicture,
    schoolId, schoolCode, entityId,
    active, emailVerified,
    emailVerificationToken, emailVerificationTokenExpiry,
    passwordResetToken, passwordResetTokenExpiry,
    failedLoginAttempts, lockedUntil,
    lastLoginAt, lastLoginIp,
    createdBy, createdAt, updatedAt
) VALUES (
    'superadmin', 'admin@sms-erp.com',
    '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewdBPj4J/VFXqDeO',
    'SUPER_ADMIN',
    'Super', 'Admin', '9999999999', NULL,
    NULL, NULL, NULL,
    TRUE, TRUE,
    NULL, NULL,
    NULL, NULL,
    0, NULL,
    NULL, NULL,
    'system', NOW(), NOW()
) ON CONFLICT (username) DO NOTHING;