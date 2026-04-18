# SMS-ERP Backend — Multi-Tenant School Management System

Spring Boot 3.2 | Java 21 | PostgreSQL | Spring Cloud | Docker

---

## Architecture

```
                    ┌─────────────────────────────────────────┐
                    │           API Gateway (:8080)           │
                    │  JWT Validation + Header Enrichment     │
                    │  X-School-Code, X-Auth-Role, X-User-Id  │
                    └──────┬──────────────┬───────────────────┘
                           │              │
              ┌────────────▼──┐    ┌──────▼───────────┐
              │ auth-service  │    │  student-service  │
              │    :8081      │    │      :8082        │
              │ sms_authDB    │    │  sms_studentDB    │
              │ (public only) │    │  schema-isolated  │
              └───────────────┘    └──────┬────────────┘
                                          │ Feign (X-School-Code forwarded)
              ┌───────────────┐    ┌──────▼────────────┐
              │ school-service│    │   fee-service     │
              │    :8084      │    │      :8083        │
              │  sms_schoolDB │    │   sms_feeDB       │
              │  schema-isol. │    │   schema-isol.    │
              └───────────────┘    └───────────────────┘
```

## Multi-Tenancy: Schema-Per-School

Each school gets its own PostgreSQL schema inside each service's database:

```
sms_studentDB
├── public              ← shared (sequences, types)
├── school_lfps_delhi   ← Little Flower PS Delhi students
├── school_dps_gzb      ← DPS Ghaziabad students
└── school_xyz_abc      ← ...
```

**How it works:**
1. API Gateway validates JWT → adds `X-School-Code: LFPS-DELHI`
2. `TenantFilter` reads header → `TenantContext.set("school_lfps_delhi")`
3. `SchemaBasedMultiTenantConnectionProvider` runs `SET search_path TO "school_lfps_delhi", public`
4. All Hibernate queries automatically hit the correct schema
5. `TenantContext.clear()` in `finally` block prevents thread pool leaks

## Quick Start

```bash
# Start all services
docker-compose up --build -d

# Check health
curl http://localhost:8080/actuator/health

# Create first school (provisions schema automatically)
curl -X POST http://localhost:8080/api/school \
  -H "Authorization: Bearer <SUPER_ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"code":"LFPS-DELHI","name":"Little Flower Public School","address":"New Delhi","currentAcademicYear":"2025-26"}'

# Swagger UI (all services aggregated)
open http://localhost:8080/swagger-ui.html
```

## Seeding Dev Data

```bash
# After docker-compose up, seed auth users:
docker exec -i sms-db-auth psql -U postgres -d sms_authDB < init-scripts/02-auth-seed.sql

# Manually provision a school schema if needed:
curl -X POST http://localhost:8080/api/school/1/provision-schema \
  -H "Authorization: Bearer <SUPER_ADMIN_TOKEN>"
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `JWT_SECRET` | (dev value) | **Change in production!** |
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_USERNAME` | `postgres` | DB user |
| `DB_PASSWORD` | `postgres` | DB password |
| `EUREKA_HOST` | `localhost` | Eureka server host |

## Service Ports

| Service | Port | Swagger |
|---------|------|---------|
| API Gateway | 8080 | http://localhost:8080/swagger-ui.html |
| Auth Service | 8081 | http://localhost:8081/swagger-ui.html |
| Student Service | 8082 | http://localhost:8082/swagger-ui.html |
| Fee Service | 8083 | http://localhost:8083/swagger-ui.html |
| School Service | 8084 | http://localhost:8084/swagger-ui.html |
| Eureka | 8761 | http://localhost:8761 (admin/sms@eureka2025) |
