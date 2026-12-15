package com.cetabhyas.exam;

import java.util.Locale;

/** Number formatting shared by the screens. */
public final class Stats {
    private Stats() {}

    /** "78%", or "—" when nothing has been attempted. */
    public static String accuracy(int right, int total) {
        if (total <= 0) return "—";
        return Math.round(right * 100.0 / total) + "%";
    }

    /** Accuracy as 0..1, or -1 when nothing has been attempted. */
    public static float ratio(int right, int total) {
        return total <= 0 ? -1f : right / (float) total;
    }

    /** Mock marks with two decimals, as on the Mocks board ("185.33"). */
    public static String marks(double m) {
        return String.format(Locale.US, "%.2f", m);
    }
}
