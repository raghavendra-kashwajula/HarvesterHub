# Financial Rules

All authoritative financial calculations run in Java using `BigDecimal` inside `com.harvesterhub.financial`. Java `double` and JavaScript floating point are never used for ledger accounting.

## Precision & Rounding

- Monetary amounts: scale `2`, `RoundingMode.HALF_UP`
- Fuel quantities: scale `3`, `RoundingMode.HALF_UP`
- Fuel unit costs: scale `4`, `RoundingMode.HALF_UP`
- Indian currency formatting: `en_IN` grouping (`₹1,25,000.00`) via `MoneyFormatter` (`@money`)
- Allocation splits: rounding remainders (e.g., `₹0.01` on `₹100.00 / 3`) are placed deterministically on the first active partner so allocated shares always sum exactly to the source total.

## Three Distinct Financial Ledgers

1. **Machine Operations Ledger (Accrual, tag `OPS`)**
   - Income earned: non-void `customer_charges` (one per completed work entry or manual charge).
   - Operating expenses incurred: `expenses` (non-fuel direct expenses + weighted-average diesel consumptions + accrued wages).
   - `Operating Profit = Income Earned - Operating Expenses`.

2. **Business Cash & Payment Ledger (Cash basis, tag `CASH`)**
   - Cash inflows: `customer_payments`, partner contributions (NOT operating income), refunds.
   - Cash outflows: `payments` for expenses, fuel purchases, wage payouts, partner reimbursements, partner distributions (NOT operating expense).
   - `Net Cash Flow = Cash Inflows - Cash Outflows`.

3. **Partnership Settlement Ledger (tag `SETTLE`)**
   - **Balance sign convention**:
     - **Positive (`+`)**: The business owes the partner (contributions, personal payments made on behalf of the business, profit allocations).
     - **Negative (`−`)**: The partner owes the business or prior obligation was settled (expense allocations, reimbursements paid, distributions paid).
   - Example: Partner A personally pays a ₹5,000 diesel bill split 50:50:
     - One `Expense` of ₹5,000 is recorded in `OPS`.
     - Partner A receives `-₹2,500` (allocated share) and `+₹5,000` (personal payment) = `+₹2,500`.
     - Partner B receives `-₹2,500` (allocated share) = `-₹2,500`.
     - Net settlement sum = `0.00`.

## Fuel Inventory Accounting

Method: **Weighted-Average Cost** (`WEIGHTED_AVERAGE`).
- **Fuel Purchase**: increases stock quantity & value, records cash outflow if paid from business cash, does **not** record an operating expense yet.
- **Fuel Consumption**: deducts stock quantity & value at current weighted-average cost per litre and creates **one** `DIESEL` operating expense linked via unique `source_fuel_consumption_id`.
- This guarantees fuel is never double-counted at both purchase and consumption.

## Receivables & Wages

- Completing work generates an `OPEN` `CustomerCharge`; partial payments record `CustomerPayment` + cash `IN` without creating duplicate charges.
- Entering wages creates an unpaid `WageEntry` (`CONFIRMED`) and linked unpaid `Expense`; paying wages records `WagePayment` + cash `OUT` and updates `amount_paid`.
