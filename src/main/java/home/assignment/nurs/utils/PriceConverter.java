package home.assignment.nurs.utils;

import java.math.BigDecimal;

public final class PriceConverter {
    private static final long SCALE = 10;
    private static final int SCALE_STRING_DIGITS = 1;
    private PriceConverter() {
    }
    public static long convertToTick(double price) {
        return Math.round(price * SCALE);
    }


    public static String convertToString(long ticks) {
        return BigDecimal.valueOf(ticks, SCALE_STRING_DIGITS).toPlainString();
    }

}
