package com.harvesterhub.financial;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Authoritative deterministic monetary utilities for HarvesterHUb.
 * Uses BigDecimal with explicit scale and HALF_UP rounding.
 */
public final class MoneyUtils {

    public static final int MONEY_SCALE = 2;
    public static final int UNIT_COST_SCALE = 4;
    public static final int QUANTITY_SCALE = 3;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    public static final BigDecimal HUNDRED = new BigDecimal("100.0000");

    private MoneyUtils() {}

    public static BigDecimal money(BigDecimal value) {
        if (value == null) return ZERO;
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal unitCost(BigDecimal value) {
        if (value == null) return BigDecimal.ZERO.setScale(UNIT_COST_SCALE, RoundingMode.HALF_UP);
        return value.setScale(UNIT_COST_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal quantity(BigDecimal value) {
        if (value == null) return BigDecimal.ZERO.setScale(QUANTITY_SCALE, RoundingMode.HALF_UP);
        return value.setScale(QUANTITY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal safeAdd(BigDecimal a, BigDecimal b) {
        return money((a == null ? BigDecimal.ZERO : a).add(b == null ? BigDecimal.ZERO : b));
    }

    public static BigDecimal safeSubtract(BigDecimal a, BigDecimal b) {
        return money((a == null ? BigDecimal.ZERO : a).subtract(b == null ? BigDecimal.ZERO : b));
    }

    public static BigDecimal multiply(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) return ZERO;
        return a.multiply(b).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Splits total amount proportionally across partner IDs using percentages (summing to 100).
     * Any rounding remainder (e.g., 0.01) is placed deterministically on the first partner key
     * so allocated shares always sum exactly to total.
     */
    public static Map<Long, BigDecimal> splitByPercentages(BigDecimal total, Map<Long, BigDecimal> percentagesByUserId) {
        BigDecimal normalizedTotal = money(total);
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        if (percentagesByUserId.isEmpty()) {
            return result;
        }
        BigDecimal sumShares = BigDecimal.ZERO;
        Long firstKey = null;
        for (Map.Entry<Long, BigDecimal> entry : percentagesByUserId.entrySet()) {
            if (firstKey == null) firstKey = entry.getKey();
            BigDecimal share = normalizedTotal
                    .multiply(entry.getValue())
                    .divide(HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
            result.put(entry.getKey(), share);
            sumShares = sumShares.add(share);
        }
        BigDecimal diff = normalizedTotal.subtract(sumShares);
        if (diff.compareTo(BigDecimal.ZERO) != 0 && firstKey != null) {
            result.put(firstKey, money(result.get(firstKey).add(diff)));
        }
        return result;
    }

    /**
     * Splits total amount equally across member user IDs.
     * Any rounding remainder is placed on the first member ID.
     */
    public static Map<Long, BigDecimal> splitEqually(BigDecimal total, List<Long> userIds) {
        BigDecimal normalizedTotal = money(total);
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        if (userIds.isEmpty()) {
            return result;
        }
        BigDecimal count = BigDecimal.valueOf(userIds.size());
        BigDecimal base = normalizedTotal.divide(count, MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal sum = BigDecimal.ZERO;
        for (Long id : userIds) {
            result.put(id, base);
            sum = sum.add(base);
        }
        BigDecimal diff = normalizedTotal.subtract(sum);
        if (diff.compareTo(BigDecimal.ZERO) != 0) {
            Long first = userIds.get(0);
            result.put(first, money(result.get(first).add(diff)));
        }
        return result;
    }

    /**
     * Calculates weighted-average cost per litre after adding a fuel purchase.
     */
    public static BigDecimal weightedAverageUnitCost(BigDecimal existingLitres, BigDecimal existingValue,
                                                     BigDecimal addedLitres, BigDecimal addedValue) {
        BigDecimal totalLitres = (existingLitres == null ? BigDecimal.ZERO : existingLitres)
                .add(addedLitres == null ? BigDecimal.ZERO : addedLitres);
        BigDecimal totalValue = (existingValue == null ? BigDecimal.ZERO : existingValue)
                .add(addedValue == null ? BigDecimal.ZERO : addedValue);
        if (totalLitres.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(UNIT_COST_SCALE, RoundingMode.HALF_UP);
        }
        return totalValue.divide(totalLitres, UNIT_COST_SCALE, RoundingMode.HALF_UP);
    }
}
