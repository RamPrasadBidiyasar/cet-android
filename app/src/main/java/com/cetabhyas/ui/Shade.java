package com.cetabhyas.ui;

/** Light or dark: which one to use, and a dark version of a light-theme colour. Plain Java, no Android. */
public final class Shade {
    private Shade() {}

    /** The theme setting: follow the phone, always light, always dark. */
    public static final String SYSTEM = "system", LIGHT = "light", DARK = "dark";

    public static boolean dark(String mode, boolean systemNight) {
        if (DARK.equals(mode)) return true;
        if (SYSTEM.equals(mode)) return systemNight;
        return false;
    }

    /**
     * The dark-theme version of a colour picked for the light theme: same hue and alpha, lightness turned over into
     * 0.10–0.90 (white paper becomes a near-black surface, dark ink becomes light), saturation eased a little so
     * tinted backgrounds do not glow.
     */
    public static int flip(int argb) {
        float r = ((argb >> 16) & 0xFF) / 255f, g = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float l = (max + min) / 2, h = 0, s = 0;
        if (max != min) {
            float d = max - min;
            s = l > .5f ? d / (2 - max - min) : d / (max + min);
            if (max == r) h = (g - b) / d + (g < b ? 6 : 0);
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h /= 6;
        }
        float nl = .10f + .80f * (1 - l);
        float ns = s * .85f;
        return (argb & 0xFF000000) | hsl(h, ns, nl);
    }

    /** HSL lightness, 0–1. */
    public static double lightness(int argb) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return (Math.max(r, Math.max(g, b)) + Math.min(r, Math.min(g, b))) / 510.0;
    }

    private static int hsl(float h, float s, float l) {
        if (s == 0) {
            int v = Math.round(l * 255);
            return v << 16 | v << 8 | v;
        }
        float q = l < .5f ? l * (1 + s) : l + s - l * s, p = 2 * l - q;
        int r = Math.round(hue(p, q, h + 1 / 3f) * 255), g = Math.round(hue(p, q, h) * 255), b = Math.round(hue(p, q, h - 1 / 3f) * 255);
        return r << 16 | g << 8 | b;
    }

    private static float hue(float p, float q, float t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1 / 6f) return p + (q - p) * 6 * t;
        if (t < 1 / 2f) return q;
        if (t < 2 / 3f) return p + (q - p) * (2 / 3f - t) * 6;
        return p;
    }
}
