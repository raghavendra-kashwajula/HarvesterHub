-- HarvesterHUb MySQL 8.x Database Provisioning Script
-- Run as a MySQL administrator (e.g., root) to create the application database,
-- optional isolated test database, and a dedicated least-privilege application account.
--
-- IMPORTANT:
-- Replace <STRONG_APP_PASSWORD> with your own strong password before executing.
-- Never commit real passwords into version control.

CREATE DATABASE IF NOT EXISTS harvesterhub
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS harvesterhub_test
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Least-privilege application account (NO SUPER, DROP DATABASE, or GRANT privileges)
CREATE USER IF NOT EXISTS 'harvesterhub_app'@'localhost'
    IDENTIFIED BY '<STRONG_APP_PASSWORD>';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON harvesterhub.* TO 'harvesterhub_app'@'localhost';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
    ON harvesterhub_test.* TO 'harvesterhub_app'@'localhost';

-- Note: DROP table privilege is included solely so Flyway can manage migrations/rollback
-- or test schema cleanup if ever needed; remove DROP in locked-down production environments.

FLUSH PRIVILEGES;
