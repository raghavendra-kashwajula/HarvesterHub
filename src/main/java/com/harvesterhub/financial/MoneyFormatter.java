package com.harvesterhub.financial;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Formats INR values in Indian numbering system (e.g. ₹1,25,000.00) consistently across templates.
 */
@Component("money")
public class MoneyFormatter {

    private static final Locale INDIA = Locale.of("en", "IN");

    public String format(BigDecimal amount) {
        if (amount == null) {
            return "₹0.00";
        }
        BigDecimal scaled = amount.setScale(2, RoundingMode.HALF_UP);
        boolean negative = scaled.compareTo(BigDecimal.ZERO) < 0;
        String formatted = formatIndianGrouping(scaled.abs());
        return (negative ? "-₹" : "₹") + formatted;
    }

    public String formatPlain(BigDecimal amount) {
        if (amount == null) return "0.00";
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public String formatLitres(BigDecimal litres) {
        if (litres == null) return "0.00 L";
        DecimalFormat df = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(INDIA));
        return df.format(litres.setScale(2, RoundingMode.HALF_UP)) + " L";
    }

    public String formatPct(BigDecimal pct) {
        if (pct == null) return "0%";
        return pct.stripTrailingZeros().toPlainString() + "%";
    }

    private String formatIndianGrouping(BigDecimal absValue) {
        String plain = absValue.toPlainString();
        int dot = plain.indexOf('.');
        String intPart = dot >= 0 ? plain.substring(0, dot) : plain;
        String decPart = dot >= 0 ? plain.substring(dot + 1) : "00";
        if (decPart.length() == 1) decPart = decPart + "0";
        if (decPart.length() > 2) decPart = decPart.substring(0, 2);

        if (intPart.length() <= 3) {
            return intPart + "." + decPart;
        }
        String lastThree = intPart.substring(intPart.length() - 3);
        String rest = intPart.substring(0, intPart.length() - 3);
        StringBuilder grouped = new StringBuilder();
        int len = rest.length();
        for (int i = 0; i < len; i++) {
            grouped.append(rest.charAt(i));
            int remaining = len - i - 1;
            if (remaining > 0 && remaining % 2 == 0) {
                grouped.append(',');
            }
        }
        return grouped + "," + lastThree + "." + decPart;
    }
}
