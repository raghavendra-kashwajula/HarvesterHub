# Database Design

Database: **MySQL 8.x** (`harvesterhub` for app, `harvesterhub_test` for isolated integration tests), `InnoDB`, `utf8mb4_unicode_ci`.

Schema is managed strictly by Flyway (`src/main/resources/db/migration/V1__initial_schema.sql` and `V2__seed_reference_data.sql`), with `spring.jpa.hibernate.ddl-auto=validate`.

## Key Tables & Constraints

- **Identity**: `roles`, `users`, `user_roles`, `user_profiles`
- **Business & Operations**: `businesses`, `machines` (`UNIQUE(business_id, registration_number)`), `machine_assignments`, `farmers`, `employees`, `work_entries`
- **Receivables**: `customer_charges` (`UNIQUE(work_entry_id)` prevents duplicate income on work edits), `customer_payments`
- **Expenses & Cash**: `expense_categories`, `expenses` (`UNIQUE(source_fuel_consumption_id)`, `UNIQUE(source_wage_entry_id)` prevent double-counting), `payments`
- **Fuel Inventory**: `fuel_purchases`, `fuel_consumptions`, `fuel_stock_movements`
- **Wages**: `wage_entries`, `wage_payments`
- **Partnerships & Vault**: `partnerships`, `partnership_members` (`UNIQUE(partnership_id, user_id)`), `agreement_versions` (`UNIQUE(partnership_id, version_no)`), `partnership_invitations` (`UNIQUE(token_hash)`), `partnership_change_requests`, `approvals` (`UNIQUE(change_request_id, approver_user_id)`), `partner_settlement_entries`
- **Closing**: `period_closings`, `closing_snapshot_lines`
- **Recruitment**: `job_listings`, `job_applications` (`UNIQUE(job_listing_id, applicant_user_id)`)
- **Audit & Notifications**: `audit_events`, `notifications`

## Monetary Precision

- Currency columns: `DECIMAL(19,2)`
- Fuel quantities: `DECIMAL(12,3)`
- Fuel unit costs / rates: `DECIMAL(19,4)`
- Partnership percentages: `DECIMAL(7,4)`
