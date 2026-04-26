package com.uniprint.util;

/**
 * Helper class for calculating print amounts
 * Maps to TypeScript calculateAmount.ts
 */
public final class AmountCalculator {

    private static final double BASE_PRICE_PER_PAGE = 1.0;
    private static final int COLOR_MULTIPLIER = 3;
    private static final int GRAYSCALE_MULTIPLIER = 1;

    private AmountCalculator() {
        // Utility class, prevent instantiation
    }

    /**
     * Calculate the total amount for printing
     * @param pageCount Number of pages
     * @param colorMode Color mode (color or grayscale)
     * @return Total amount
     */
    public static double calculate(int pageCount, String colorMode) {
        if (pageCount <= 0) {
            throw new IllegalArgumentException("Invalid number of pages");
        }

        int multiplier = isColor(colorMode) ? COLOR_MULTIPLIER : GRAYSCALE_MULTIPLIER;
        double totalAmount = BASE_PRICE_PER_PAGE * pageCount * multiplier;

        // Round to 2 decimal places
        return Math.round(totalAmount * 100.0) / 100.0;
    }

    /**
     * Check if color mode is color
     * @param colorMode Color mode string
     * @return true if color mode is color
     */
    private static boolean isColor(String colorMode) {
        return "color".equalsIgnoreCase(colorMode);
    }
}
