package com.harvesterhub.financial;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MoneyUtilsTest {

    @Test
    void operatingProfitExampleMatchesRequirement() {
        BigDecimal income = new BigDecimal("20000");
        BigDecimal diesel = new BigDecimal("5000");
        BigDecimal driverWage = new BigDecimal("1000");
        BigDecimal helperWage = new BigDecimal("500");
        BigDecimal meals = new BigDecimal("500");

        BigDecimal totalExpenses = diesel.add(driverWage).add(helperWage).add(meals);
        BigDecimal operatingProfit = MoneyUtils.safeSubtract(income, totalExpenses);

        assertEquals(new BigDecimal("7000.00"), MoneyUtils.money(totalExpenses));
        assertEquals(new BigDecimal("13000.00"), operatingProfit);

        Map<Long, BigDecimal> pct = new LinkedHashMap<>();
        pct.put(1L, new BigDecimal("50"));
        pct.put(2L, new BigDecimal("50"));
        Map<Long, BigDecimal> alloc = MoneyUtils.splitByPercentages(operatingProfit, pct);

        assertEquals(new BigDecimal("6500.00"), alloc.get(1L));
        assertEquals(new BigDecimal("6500.00"), alloc.get(2L));
    }

    @Test
    void splitEquallyPreservesExactTotalWithRemainderOnFirstMember() {
        Map<Long, BigDecimal> shares = MoneyUtils.splitEqually(new BigDecimal("100.00"), List.of(10L, 20L, 30L));
        assertEquals(new BigDecimal("33.34"), shares.get(10L));
        assertEquals(new BigDecimal("33.33"), shares.get(20L));
        assertEquals(new BigDecimal("33.33"), shares.get(30L));
        BigDecimal sum = shares.values().stream().reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
        assertEquals(new BigDecimal("100.00"), sum);
    }

    @Test
    void dieselPayerVsAllocationBalancesReconcileToZero() {
        BigDecimal diesel = new BigDecimal("5000.00");
        Map<Long, BigDecimal> shares = MoneyUtils.splitEqually(diesel, List.of(1L, 2L));
        BigDecimal partnerABalance = MoneyUtils.safeSubtract(diesel, shares.get(1L)); // paid 5000, share 2500
        BigDecimal partnerBBalance = MoneyUtils.safeSubtract(BigDecimal.ZERO, shares.get(2L)); // paid 0, share 2500

        assertEquals(new BigDecimal("2500.00"), partnerABalance);
        assertEquals(new BigDecimal("-2500.00"), partnerBBalance);
        assertEquals(new BigDecimal("0.00"), MoneyUtils.safeAdd(partnerABalance, partnerBBalance));
    }

    @Test
    void weightedAverageFuelCostCalculatesDeterministically() {
        // 100 L @ 90 = 9000; add 100 L @ 100 = 10000 -> total 200 L, 19000 -> 95.0000/L
        BigDecimal avg = MoneyUtils.weightedAverageUnitCost(
                new BigDecimal("100.000"), new BigDecimal("9000.00"),
                new BigDecimal("100.000"), new BigDecimal("10000.00")
        );
        assertEquals(new BigDecimal("95.0000"), avg);
    }

    @Test
    void indianCurrencyFormatterUsesIndianGrouping() {
        MoneyFormatter fmt = new MoneyFormatter();
        assertEquals("₹20,000.00", fmt.format(new BigDecimal("20000")));
        assertEquals("₹1,25,000.50", fmt.format(new BigDecimal("125000.5")));
        assertEquals("-₹2,500.00", fmt.format(new BigDecimal("-2500")));
        assertEquals("₹0.00", fmt.format(null));
    }
}
