package com.wrapped.render;

/** Roman numerals for banners carved in temple capitals, where a "1" would read as an "I" anyway. */
public final class Roman {
    private static final int[] VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] SIGNS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    private Roman() {
    }

    /** The numeral for n; zero and negative numbers have none and stay as digits. */
    public static String numeral(int n) {
        if (n <= 0) return Integer.toString(n);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < VALUES.length; i++) {
            while (n >= VALUES[i]) {
                out.append(SIGNS[i]);
                n -= VALUES[i];
            }
        }
        return out.toString();
    }
}
