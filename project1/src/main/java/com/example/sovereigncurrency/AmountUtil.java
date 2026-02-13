package com.example.sovereigncurrency;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class AmountUtil {
    private static final DecimalFormat FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        FORMAT = new DecimalFormat("0.##", symbols);
        FORMAT.setRoundingMode(RoundingMode.HALF_UP);
    }

    private AmountUtil() {
    }

    public static double parsePositive(String input, double max) {
        BigDecimal value;
        try {
            value = new BigDecimal(input);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("数字格式无效。");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("数量必须大于 0。");
        }
        if (value.compareTo(BigDecimal.valueOf(max)) > 0) {
            throw new IllegalArgumentException("数量超过允许的上限。");
        }
        return value.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static boolean isWhole(double value) {
        return Math.abs(value - Math.rint(value)) < 0.000001;
    }

    public static String format(double value) {
        return FORMAT.format(value);
    }
}
