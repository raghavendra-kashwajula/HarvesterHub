# Implementation Status

Status values: `NOT STARTED`, `IN PROGRESS`, `IMPLEMENTED`, `TESTED`, `VERIFIED`.

| Feature | Frontend | Backend | DB | Auth | Tests | Status | Notes |
|---|---|---|---|---|---|---|---|
| Scaffolding & Maven Wrapper | — | Done | — | — | `.\mvnw.cmd package` PASSED | TESTED | Spring Boot 3.5.16, Java 25 LTS target, Bootstrap 5.3.3 local, 118 source files |
| Flyway MySQL Schema | — | Done | V1+V2 | — | Blocked on MySQL credentials | IMPLEMENTED | `ERROR 1045` passwordless root; run `database/setup.sql` to verify live |
| Auth, Role Select & Registration | Done | Done | Done | BCrypt + CSRF | Unit tested | TESTED | Self-reg ADMIN blocked |
| Owner Dashboard | Done | Done | Done | OWNER/ADMIN | Pending live MySQL | IMPLEMENTED | Real DB queries, 6-month trend bars |
| Machines CRUD & History | Done | Done | Done | Business scoped | Pending live MySQL | IMPLEMENTED | Unique reg/business, soft retire |
| Daily Work & Auto Charge | Done | Done | Done | Business scoped | Pending live MySQL | IMPLEMENTED | Unique `work_entry_id` prevents duplicates |
| Farmers & Partial Payments | Done | Done | Done | Business scoped | Unit tested | TESTED | Overpayment blocked |
| Expenses & Cash Ledger | Done | Done | Done | Business scoped | Unit tested | TESTED | Payer vs allocation separated |
| Fuel Weighted-Avg Inventory | Done | Done | Done | Business scoped | Unit tested | TESTED | No double-counting |
| Employees & Wage Ledger | Done | Done | Done | Business / self | Pending live MySQL | IMPLEMENTED | Unpaid accrual default |
| Partnerships & Vault | Done | Done | Done | Token + email | Unit tested | TESTED | SHA-256 hash, expiry, one-time use |
| Change Requests & Approvals | Done | Done | Done | Independent | Unit tested | TESTED | Self-approval & stale version blocked |
| Settlements & Closing | Done | Done | Done | Member scoped | Pending live MySQL | IMPLEMENTED | Frozen snapshot lines |
| Recruitment & Applications | Done | Done | Done | Cross-biz blocked | Pending live MySQL | IMPLEMENTED | Public browse + apply + withdraw |
| Reports, Audit, Notifications | Done | Done | Done | Role scoped | Pending live MySQL | IMPLEMENTED | Print-friendly INR reports |
