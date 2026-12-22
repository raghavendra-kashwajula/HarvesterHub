# HarvesterHUb Requirements Checklist

| ID | Requirement | Module | Status |
|---|---|---|---|
| R-01 | Single Spring Boot 3.x + Thymeleaf + Bootstrap 5 + MySQL 8.x MVC app | Platform | IMPLEMENTED |
| R-02 | No prohibited JS SPA, Node app server, Postgres, MongoDB, or H2 | Platform | IMPLEMENTED |
| R-03 | Spring Security login, logout, BCrypt, CSRF, session fixation | Security | IMPLEMENTED |
| R-04 | Pre-login role selection (intent only, never grants authority) | Security | IMPLEMENTED |
| R-05 | Public registration forbids self-assigning ADMIN role | Security | TESTED |
| R-06 | Resource-level authorization (business, partnership, driver self-only) | Security | IMPLEMENTED |
| R-07 | Initial ADMIN provisioning via env vars (zero hard-coded credentials) | Security | IMPLEMENTED |
| R-08 | Owner dashboard with live DB KPIs linked to detailed views | Owner | IMPLEMENTED |
| R-09 | Machine management (CRUD, search, filter, driver assign, retire keeps history) | Machines | IMPLEMENTED |
| R-10 | Daily agricultural work entries linked to single CustomerCharge | Operations | IMPLEMENTED |
| R-11 | Edit work entry synchronizes charge without duplicating income | Operations | IMPLEMENTED |
| R-12 | Farmer receivables & partial payments (never create duplicate charge) | Farmers | TESTED |
| R-13 | BigDecimal money engine with explicit HALF_UP rounding and `en_IN` locale | Finance | TESTED |
| R-14 | Three ledgers separated: Operations, Cash Flow, Partnership Settlement | Finance | IMPLEMENTED |
| R-15 | Fuel purchase & consumption using weighted-average inventory cost | Fuel | TESTED |
| R-16 | Payer vs allocation rule (one expense, separate partner credit & shares) | Partnerships | TESTED |
| R-17 | Employees (drivers/helpers), wage accrual separate from wage payments | Wages | IMPLEMENTED |
| R-18 | Partnerships with separate profit-share and expense-share percentages | Partnerships | IMPLEMENTED |
| R-19 | Partnership Vault (CSPRNG token, SHA-256 hash, email binding, expiry) | Vault | TESTED |
| R-20 | Immutable AgreementVersion history preserved on acceptance/changes | Vault | IMPLEMENTED |
| R-21 | Change requests require independent partner approval (no self-approval) | Approvals | TESTED |
| R-22 | Optimistic concurrency staleness check on change requests | Approvals | TESTED |
| R-23 | Monthly period closing snapshot & locked work entries | Closing | IMPLEMENTED |
| R-24 | Driver recruitment listings, applications, status tracking, withdrawal | Recruitment | IMPLEMENTED |
| R-25 | Cross-business recruitment application isolation | Recruitment | IMPLEMENTED |
| R-26 | Financial reports (today, custom range, prev month, FY, per machine) | Reports | IMPLEMENTED |
| R-27 | In-app notifications & audit trail (no secrets logged) | Audit | IMPLEMENTED |
| R-28 | Live MySQL end-to-end startup and browser workflow verification | QA | PENDING DB USER CREDENTIALS |
