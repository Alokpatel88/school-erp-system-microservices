-- SMS-ERP Multi-Tenant Database Initialization
-- Runs once when postgres-shared container starts for the first time.
-- Creates the three service databases inside the shared Postgres instance.

-- student-service database
SELECT 'CREATE DATABASE sms_studentDB'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'sms_studentdb') \gexec

-- fee-service database
SELECT 'CREATE DATABASE sms_feeDB'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'sms_feedb') \gexec

-- school-service database (created by POSTGRES_DB env var, this is a no-op)
SELECT 'CREATE DATABASE sms_schoolDB'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'sms_schooldb') \gexec

-- Grant all to postgres user
GRANT ALL PRIVILEGES ON DATABASE sms_studentDB TO postgres;
GRANT ALL PRIVILEGES ON DATABASE sms_feeDB     TO postgres;
GRANT ALL PRIVILEGES ON DATABASE sms_schoolDB  TO postgres;

-- Note: Tenant schemas (school_lfps_delhi, etc.) are created dynamically
-- by SchemaInitializer.createSchemaIfAbsent() when a new school is onboarded.
-- Hibernate ddl-auto: update creates tables in the schema on first request.
