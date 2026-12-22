<div align="center">

# 🌾 HarvesterHUb

### A unified management platform for combine-harvester businesses

Track field operations, customers, income, expenses, diesel inventory, wages, and business partnerships from one web application.

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.x-4479A1?logo=mysql&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/UI-Thymeleaf-005F0F)
![Build](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)

</div>

---

## 📌 Overview

**HarvesterHUb** is a full-stack web application designed for combine-harvester owners and their teams. It brings day-to-day field operations and business accounting into one place, reducing scattered records and making it easier to understand operational performance and outstanding payments.

The project is built with Java and Spring Boot, server-rendered Thymeleaf pages, and MySQL. Flyway manages versioned database migrations.

## ✨ Features

- **Owner dashboard** — overview of income, operating expenses, operating profit, cash movement, receivables, fleet status, and diesel stock.
- **Machine management** — maintain harvester records and review machine-level performance.
- **Daily work records** — record the work date, machine, farmer/customer, crop or work type, area, agreed rate, driver/helper, and completion status.
- **Farmers and receivables** — record customer charges, partial collections, payment methods, balances, and payment history.
- **Income and expenses** — keep operational financial records and review business performance.
- **Fuel inventory** — record fuel purchases and consumption and track diesel stock.
- **Drivers, helpers, and wages** — manage staff information and wage-related records.
- **Partnership management** — track partnership details, allocations, approvals, and settlements.
- **Reports and audit history** — review business records and activity history.
- **Recruitment workflows** — publish driver/helper opportunities and manage applications.

> Features shown in the application depend on the user's role and the current database state.

## 🖥️ Application Screenshots

### Owner dashboard

A summary of operational performance, cash movement, receivables, fleet status, and diesel inventory.

![HarvesterHUb owner dashboard](docs/screenshots/dashboard.png)

### Daily work entry

Record completed agricultural work and the charge associated with the work entry.

![HarvesterHUb daily work](docs/screenshots/daily-work.png)

### Farmers and receivables

Review customer charges, partial payments, outstanding balances, and payment history.

![HarvesterHUb farmers and receivables](docs/screenshots/farmers-receivables.png)

## 🧰 Technology Stack

| Layer | Technology |
|---|---|
| Language | Java 25 |
| Backend | Spring Boot 3.5.16, Spring MVC |
| Persistence | Spring Data JPA, Hibernate |
| Authentication and authorization | Spring Security |
| Frontend | Thymeleaf, HTML5, CSS3, JavaScript, Bootstrap 5.3.3 |
| Database | MySQL 8.x |
| Database migrations | Flyway |
| Build | Maven / Maven Wrapper |
| Testing | JUnit-based Spring Boot test dependencies, Spring Security Test |

## 🏗️ Architecture

The application follows a layered Spring MVC architecture:

```text
Browser
   │
   ▼
Thymeleaf templates + Bootstrap UI
   │ HTTP requests
   ▼
Spring MVC Controllers
   │
   ▼
Service / Business Logic
   │
   ├── Financial calculations
   ├── Work and receivables
   ├── Fuel and expenses
   ├── Wages and partnerships
   └── Reporting and audit
   │
   ▼
Spring Data JPA / Hibernate
   │
   ▼
MySQL 8.x  ◄── Flyway versioned migrations
```

More details are available in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) and [`docs/DATABASE_DESIGN.md`](docs/DATABASE_DESIGN.md).

## 🔄 Typical Project Workflow

1. The owner signs in and manages machines, farmers/customers, and team members.
2. Daily agricultural work is recorded against a machine and customer.
3. Completed work produces a customer charge/receivable according to the application rules.
4. Customer collections are recorded against outstanding balances; partial payments reduce the balance.
5. Expenses, fuel purchases, fuel consumption, and wages are recorded in their respective workflows.
6. The dashboard and reports summarize operational performance, cash movement, stock, and outstanding amounts.
7. Partnership allocation, approval, and settlement features support shared-business accounting where configured.

## 🚀 Getting Started (Windows)

### Prerequisites

- Windows 10/11
- **JDK 25** available on `PATH`
- MySQL Server 8.x running locally or a reachable MySQL instance
- Git

Check Java and Maven availability:

```powershell
java -version
.\mvnw.cmd -version
```

### 1. Clone the repository

```powershell
git clone https://github.com/YOUR-USERNAME/HarvesterHUb.git
cd HarvesterHUb
```

Replace `YOUR-USERNAME` with your GitHub username and use the repository URL you create.

### 2. Configure the database

Review [`database/setup.sql`](database/setup.sql), then run it using your MySQL administrator account. The script creates the application database and a dedicated application account; replace its password placeholder locally before executing it.

From PowerShell, set the credentials for the current terminal session:

```powershell
$env:HARVESTERHUB_DB_USERNAME = "harvesterhub_app"
$env:HARVESTERHUB_DB_PASSWORD = "YOUR_LOCAL_DATABASE_PASSWORD"
```

Before starting the app, ensure `src/main/resources/application.properties` reads the password from the environment, for example:

```properties
spring.datasource.password=${HARVESTERHUB_DB_PASSWORD:}
harvesterhub.bootstrap-admin.password=${HARVESTERHUB_BOOTSTRAP_ADMIN_PASSWORD:}
```

Set `HARVESTERHUB_BOOTSTRAP_ADMIN_PASSWORD` only if you use the optional bootstrap-admin provisioning feature. Do not commit actual passwords in source files.

### 3. Run tests

```powershell
.\mvnw.cmd test
```

The project owner last reported **14 tests passing** in the local development environment on 22 December 2026. Run the tests again after cloning to confirm the current checkout and machine setup.

### 4. Start the application

```powershell
.\mvnw.cmd spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080) in your browser.

Flyway applies the versioned migrations under `src/main/resources/db/migration` at startup. Do not manually drop or recreate an existing database to troubleshoot a startup issue.

## 📚 Project Documentation

- [Requirements](docs/REQUIREMENTS.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Database design](docs/DATABASE_DESIGN.md)
- [Financial rules](docs/FINANCIAL_RULES.md)
- [Security and account notes](docs/SECURITY.md)
- [Testing guide](docs/TESTING.md)
- [User guide](docs/USER_GUIDE.md)
- [Implementation status](docs/IMPLEMENTATION_STATUS.md)

## 🧪 Testing

Run the automated test suite with:

```powershell
.\mvnw.cmd test
```

A passing unit-test suite is useful, but it does not replace manually checking the main user journeys against a running MySQL database (login, daily work entry, customer payment collection, fuel purchase/consumption, and dashboard totals).

## 🎓 Project Context

Created as an educational full-stack project for agricultural business operations and accounting. It demonstrates layered Java application design, relational persistence, role-based web workflows, database migrations, and financial record handling.

## 📄 License

No license has been added yet. Unless a license is added, the default copyright rules apply; contact the repository owner before reusing or redistributing this project.
