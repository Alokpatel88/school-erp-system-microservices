-- SMS-ERP Multi-Tenant Database Initialization
-- Run this ONCE on a fresh PostgreSQL instance (local dev without Docker).
--
-- For Docker: use init-scripts/00-init-databases.sql (auto-run by postgres container)

CREATE DATABASE sms_authDB;
CREATE DATABASE sms_studentDB;
CREATE DATABASE sms_feeDB;
CREATE DATABASE sms_schoolDB;

GRANT ALL PRIVILEGES ON DATABASE sms_authDB    TO postgres;
GRANT ALL PRIVILEGES ON DATABASE sms_studentDB TO postgres;
GRANT ALL PRIVILEGES ON DATABASE sms_feeDB     TO postgres;
GRANT ALL PRIVILEGES ON DATABASE sms_schoolDB  TO postgres;

-- After creating a school via POST /api/school,
-- SchemaInitializer auto-creates the tenant schema.
-- To manually create the dev school schema:
--
-- \c sms_studentDB
-- CREATE SCHEMA IF NOT EXISTS school_dev_school;
--
-- \c sms_feeDB
-- CREATE SCHEMA IF NOT EXISTS school_dev_school;
--
-- \c sms_schoolDB
-- CREATE SCHEMA IF NOT EXISTS school_dev_school;
