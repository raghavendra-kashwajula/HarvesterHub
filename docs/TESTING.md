# Testing Strategy & Verification

## Test Stack

- JUnit 5 + Mockito (compatible with Spring Boot 3.5.16)
- Zero H2 in-memory database (per mandatory MySQL 8.x rule)

## Automated Unit Tests

| Test Class | Covers |
|---|---|
| `MoneyUtilsTest` | ₹20,000 / ₹7,000 / ₹13,000 operating profit, 50:50 split, remainder determinism (`₹100 / 3`), diesel payer-vs-allocation net zero reconciliation, weighted-average diesel cost, Indian `₹1,25,000.50` formatting |
| `AccountSecurityServiceTest` | Blocks self-registration as `ADMIN`, rejects short passwords, verifies BCrypt hashing and automatic owner business creation |
| `PartnershipVaultSecurityTest` | Blocks acceptance by mismatched email, rejects & expires timed-out tokens, blocks requester self-approval, marks stale optimistic-version requests as `SUPERSEDED` |
| `FarmerReceivablesTest` | Partial payment (₹15,000 charge, ₹6,000 payment -> ₹9,000 balance) without duplicating charge, rejects overpayment |

## Commands

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```
