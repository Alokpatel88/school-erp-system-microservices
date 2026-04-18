-- ══════════════════════════════════════════════════════════════════════════
--  SMS-ERP — Auth Service Initial Data (sms_authDB)
--  Run after auth-service starts and creates tables:
--    psql -U postgres -d sms_authDB -f init-scripts/02-auth-seed.sql
--
--  Login credentials after seeding:
--    Username: superadmin
--    Password: Admin@1234
-- ══════════════════════════════════════════════════════════════════════════

-- Insert SUPER_ADMIN
-- BCrypt hash of 'Admin@1234' (strength 12)
INSERT INTO users (
    username, email, password, role,
    first_name, last_name,
    school_code, active, email_verified,
    failed_login_attempts,
    created_at, updated_at
) VALUES (
    'superadmin',
    'admin@sms-erp.com',
    '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewdBPj4J/VFXqDeO',
    'SUPER_ADMIN',
    'Super', 'Admin',
    null,
    true, true,
    0,
    NOW(), NOW()
) ON CONFLICT (username) DO NOTHING;

-- Optional: seed a school admin for the demo school
-- This school admin can be used to test school-level features
-- First ensure the school exists (run 01-school-data.sql first)
INSERT INTO users (
    username, email, password, role,
    first_name, last_name,
    school_id, school_code, active, email_verified,
    failed_login_attempts,
    created_at, updated_at
)
SELECT
    'schooladmin',
    'schooladmin@lfpsdelhi.com',
    '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewdBPj4J/VFXqDeO',
    'SCHOOL_ADMIN',
    'School', 'Admin',
    1, 'LFPS-DELHI', true, true,
    0,
    NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'schooladmin');

SELECT 'Seed complete — superadmin/Admin@1234 and schooladmin/Admin@1234 created' AS result;
