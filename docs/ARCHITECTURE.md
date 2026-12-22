# Architecture

HarvesterHUb uses a single server-rendered Spring Boot 3.5.16 MVC application built with Maven and Java 25 LTS target.

## Layer Responsibilities

- **Controller layer (`com.harvesterhub.controller`)**: Receives HTTP requests, binds form inputs, calls service methods, sets flash messages, returns Thymeleaf views, and follows Post-Redirect-Get (PRG). Contains no authoritative financial math.
- **Service layer (`com.harvesterhub.service`, `com.harvesterhub.financial`)**: Owns business rules, BigDecimal financial calculations, partnership vault workflows, approvals, period closing, and `@Transactional` boundaries.
- **Security layer (`com.harvesterhub.security`)**: Configures Spring Security 6, BCrypt hashing, CSRF protection, session fixation protection, role-based routing, and resource-level guards via `AuthorizationService`.
- **Repository layer (`com.harvesterhub.repository`)**: Spring Data JPA repositories backed by MySQL 8.x (`InnoDB`, `utf8mb4`).
- **Entity layer (`com.harvesterhub.entity`)**: Normalized JPA entities with explicit `DECIMAL(19,2)` / `DECIMAL(12,3)` / `DECIMAL(19,4)` precision, `@Version` optimistic locking, and audit timestamps.
- **Database migrations (`src/main/resources/db/migration`)**: Versioned Flyway SQL scripts (`V1__initial_schema.sql`, `V2__seed_reference_data.sql`). Hibernate runs with `ddl-auto=validate`.
- **Frontend (`src/main/resources/templates`, `src/main/resources/static`)**: Thymeleaf templates with shared fragments (`fragments/layout.html`), vendored Bootstrap 5.3.3, custom `/unslop` ledger CSS (`app.css`), and lightweight browser JavaScript (`app.js`).

## Package Structure

```text
com.harvesterhub
├── audit/        # AuditService (immutable business & security event log)
├── config/       # BootstrapAdminInitializer (env-var based, no hard-coded secrets)
├── controller/   # Thin MVC controllers
├── entity/       # JPA entities + entity.enums
├── exception/    # GlobalExceptionHandler, BusinessRuleException, ResourceNotFoundException
├── financial/    # MoneyUtils, MoneyFormatter (en_IN), FinancialEngineService
├── repository/   # Spring Data JPA repositories
├── security/     # SecurityConfig, CustomUserDetails, AuthorizationService
└── service/      # Account, Machine, WorkEntry, Farmer, Fuel, EmployeeWage, ExpensePayment, Partnership, Closing, Recruitment, Notification
```
