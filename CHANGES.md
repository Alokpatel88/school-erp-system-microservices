# SMS-ERP — Multi-Tenancy & Architecture Improvements

## Version 2.0.0

---

## Backend: Schema-Per-Tenant Multi-Tenancy

### New Files in `common` module

| File | Purpose |
|------|---------|
| `tenant/TenantContext.java` | ThreadLocal holder for current school schema; `toSchemaName("LFPS-DELHI")` → `"school_lfps_delhi"` |
| `tenant/TenantFilter.java` | `@Order(HIGHEST_PRECEDENCE)` servlet filter; reads `X-School-Code` → sets `TenantContext` → clears in `finally` |
| `tenant/TenantRoutingDataSource.java` | Extends `AbstractRoutingDataSource`; routes via `TenantContext.getCurrentTenant()` |
| `tenant/SchemaInitializer.java` | `CREATE SCHEMA IF NOT EXISTS` — idempotent; called on school creation |
| `tenant/TenantDataSourceConfig.java` | `@Bean DataSource` — HikariCP pool wrapped by `TenantRoutingDataSource` |
| `tenant/MultiTenantJpaConfig.java` | Hibernate `SCHEMA` strategy — wires `ConnectionProvider` + `TenantIdentifierResolver` |
| `tenant/TenantFeignInterceptor.java` | Forwards `X-School-Code` on all Feign inter-service calls (fee→student) |
| `tenant/TenantSchemaInterceptor.java` | Sets `search_path` at connection level when needed programmatically |
| `tenant/hibernate/SchemaBasedTenantIdentifierResolver.java` | Returns `TenantContext.getCurrentTenant()` to Hibernate |
| `tenant/hibernate/SchemaBasedMultiTenantConnectionProvider.java` | Sets `SET search_path = "school_xxx", public` per connection; resets on release |

### Modified Services

**student-service:**
- `TenantConfig.java` — imports `TenantDataSourceConfig` + `MultiTenantJpaConfig`
- `StudentService.java` — tenant-scoped admission number generation (no cross-school collisions); `RuntimeException` → `BusinessException`/`ResourceNotFoundException`
- `StudentRepository.java` — added `countByAcademicYear()` for per-tenant sequence
- `SecurityConfig.java` — `/api/students/*/fee-summary` is permitAll for Feign calls
- `application.yml` — added `sms.entity.base-packages`, `open-in-view: false`

**fee-service:**
- `TenantConfig.java` — same pattern as student-service
- `application.yml` — added `sms.entity.base-packages`, `open-in-view: false`

**school-service:**
- `TenantConfig.java` — same pattern
- `SchoolService.java` — calls `SchemaInitializer.createSchemaIfAbsent()` on `createSchool()`; added `provisionSchema()` and `listProvisionedSchemas()` for admin use
- `SchoolControllers.java` — added `POST /api/school/{id}/provision-schema` and `GET /api/school/admin/schemas` endpoints
- `application.yml` — updated

**auth-service:**
- `TenantConfig.java` — installs `TenantFilter` only; auth DB stays on `public` schema (users are global)

### Infrastructure

**docker-compose.yml:**
- Reduced from 4 PostgreSQL instances to 2:
  - `postgres-auth` — auth DB only (global, non-tenant)
  - `postgres-shared` — student + fee + school DBs (schema-isolated per tenant)
- Saves memory, simplifies ops

**init-scripts/00-init-databases.sql:**
- Creates `sms_studentDB`, `sms_feeDB`, `sms_schoolDB` on `postgres-shared` startup

---

## Backend: Code Quality Improvements

- `StudentService` — `RuntimeException` replaced with `BusinessException`/`ResourceNotFoundException`
- All service `application.yml` — `open-in-view: false` (prevents lazy-load issues)
- Admission number format changed to `{SCHOOL_PREFIX}/{YEAR}/{CLASS}/{SEQ:4}` — fully tenant-scoped

---

## Frontend: Signal-Based Architecture

### Modernized Services (all use Signals + Computed)

| Service | Signals | Computed | Action methods |
|---------|---------|----------|----------------|
| `StudentService` | 10 private signals | `hasStudents`, `isEmpty`, `totalPages`, `hasNextPage`, `hasPrevPage`, `activeCount`, `defaulterCount`, `totalStudents` | `loadAll()`, `search()`, `enroll()`, `update()`, `delete()`, `setAcademicYear()`, `nextPage()`, `prevPage()` |
| `FeeService` | 9 private signals | `collectionPercent`, `totalCollected`, `totalPending`, `overdueCount`, `partialCount`, `hasOverdue`, `totalPages` | `loadFeeStats()`, `loadStructures()`, `loadLedgersByStatus()`, `searchLedgers()`, `recordPayment()`, `markOverdue()` |
| `SchoolService` | 8 private signals | `schoolCount`, `activeSchools`, `hasNotices`, `hasTickerNotices`, `currentYearLabel`, `schoolName`, `schoolLogo`, `primaryColor` | `loadAll()`, `loadById()`, `createSchool()`, `updateSchool()`, `loadNotices()`, `loadCurrentYear()` |

### New Shared Components

| Component | Purpose |
|-----------|---------|
| `ConfirmDialogComponent` | Reusable delete/action confirmation; types: `danger`/`warning`/`info` |
| `SearchInputComponent` | Self-contained debounced search (400ms); emits `search` and `cleared` events; eliminates `Subject`+`takeUntil` boilerplate from feature components |
| `PageHeaderComponent` | Title + subtitle + icon + breadcrumbs + projected action buttons |
| `LoadingSpinnerComponent` | Inline or overlay spinner; accepts `size`, `overlay`, `message` inputs |

### New Shared Pipes

| Pipe | Usage |
|------|-------|
| `CurrencyPipe` (`smsCurrency`) | Smart Indian currency format: `1500000` → `₹15L`, `25000` → `₹25K` |
| `StatusBadgePipe` (`statusBadge`) | `'ACTIVE' \| statusBadge:'student'` → `'badge-success'` |
| `StatusLabelPipe` (`statusLabel`) | `'OVERDUE' \| statusLabel:'payment'` → `'Overdue'` |

### Modernized Feature Components

**DashboardComponent:**
- Reads `studentSvc.activeCount`, `feeSvc.totalCollected` etc. directly as signal references
- Zero local signal duplication
- `isFullyLoaded` computed from all three service loading states

**StudentsComponent:**
- Uses `SearchInputComponent` — no more manual `Subject`/`debounceTime`/`takeUntil` in component
- Uses `ConfirmDialogComponent` for delete confirmation
- Uses `PageHeaderComponent` for consistent header
- Delegates pagination to `studentSvc.nextPage()`/`prevPage()`

**FeeManagementComponent:**
- Reads all stats directly from `feeSvc.*` signals
- `loadFeeStats()` called once in `ngOnInit()` — stats auto-update on payments

---

## Request Flow (Multi-Tenancy)

```
Angular (Bearer JWT)
  → API Gateway
      → validates JWT
      → adds X-School-Code: LFPS-DELHI to request
  → student-service
      → TenantFilter.doFilter()
          → TenantContext.setCurrentTenant("LFPS-DELHI")
          → schema = "school_lfps_delhi"
      → Hibernate opens Session
          → SchemaBasedTenantIdentifierResolver.resolveCurrentTenantIdentifier()
              → returns "school_lfps_delhi"
          → SchemaBasedMultiTenantConnectionProvider.getConnection("school_lfps_delhi")
              → SET search_path TO "school_lfps_delhi", public
      → StudentRepository.findByAcademicYear("2025-26")
          → SELECT * FROM students WHERE ...
          → hits school_lfps_delhi.students table
      → TenantContext.clear()  ← always in finally block
```
