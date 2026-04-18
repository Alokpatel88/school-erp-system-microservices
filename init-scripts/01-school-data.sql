-- SMS-ERP Seed Data (Multi-Tenant Edition)
-- Run this AFTER the application has started at least once
-- (Hibernate will have created the tables in each schema).

-- ── School record (stored in public schema of sms_schoolDB) ──────────────
\c sms_schoolDB

INSERT INTO schools (
    code, name, short_name, tagline, address, city, state, pincode, country,
    phone, email, current_academic_year, currency, currency_symbol,
    subscription_plan, active, created_at, updated_at
) VALUES (
    'LFPS-DELHI',
    'Little Flower Public School',
    'LFPS',
    'Nurturing Excellence Since 1985',
    '12, Sector 4, Rohini',
    'New Delhi', 'Delhi', '110085', 'India',
    '+91-11-27051234', 'admin@lfps.edu.in',
    '2025-26',
    'INR', '₹',
    'STANDARD', true,
    NOW(), NOW()
) ON CONFLICT (code) DO NOTHING;

-- ── Seed school schema (run AFTER SchemaInitializer creates the schema) ──
-- SchemaInitializer is called automatically when the school is created via API.
-- For local dev, you can also manually trigger:
--   POST /api/school/{id}/provision-schema
