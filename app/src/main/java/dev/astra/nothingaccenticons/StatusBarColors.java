package dev.astra.nothingaccenticons;

/** Theme shade selection only. Battery states and thresholds remain entirely in SystemUI. */
final class StatusBarColors {
    static int headerTextShade(String style, int color) {
        if (style == null) return 0;
        return switch (style) {
            case "com.android.systemui:style/TextAppearance.QS.Status.NT_CLOCK",
                    "com.android.systemui:style/TextAppearance.QS.Status.NT_DATE",
                    "com.android.systemui:style/TextAppearance.QS.Status.NT_BATTERY" -> foregroundShade(color);
            default -> 0;
        };
    }

    static int foregroundShade(int color) {
        if ((color >>> 24) == 0) return 0;
        int red = (color >> 16) & 255, green = (color >> 8) & 255, blue = color & 255;
        int max = Math.max(red, Math.max(green, blue));
        int min = Math.min(red, Math.min(green, blue));
        // Same warm-white allowance as WidgetTint: Iconify themes reach about #feeee4.
        return max - min > 32 ? 0 : max >= 128 ? 100 : 700;
    }

    /**
     * A status bar colour keeps its hue but not its luminance: the background it sits on is decided
     * elsewhere, so a light colour on a light shade would disappear. Tones are moved only as far as
     * the contrast band needs, the way Android's own tone 100/700 endpoints behave.
     */
    static int legible(int color, int shade) {
        if (shade != 100 && shade != 700) return color;
        boolean light = shade == 100;
        float target = light ? 0.45f : 0.08f;
        for (int percent = 0; percent <= 100; percent += 5) {
            int mixed = mix(color, light ? 0xffffffff : 0xff000000, percent);
            float luminance = luminance(mixed);
            if (light ? luminance >= target : luminance <= target) return mixed;
        }
        return (color & 0xff000000) | (light ? 0x00ffffff : 0x00000000);
    }

    private static int mix(int from, int to, int percent) {
        int alpha = from & 0xff000000;
        int result = alpha;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int source = (from >> shift) & 255, target = (to >> shift) & 255;
            result |= (source + (target - source) * percent / 100) << shift;
        }
        return result;
    }

    /** WCAG relative luminance: green carries most of the perceived brightness. */
    private static float luminance(int color) {
        return 0.2126f * channel((color >> 16) & 255) + 0.7152f * channel((color >> 8) & 255)
                + 0.0722f * channel(color & 255);
    }

    private static float channel(int value) {
        float unit = value / 255f;
        return unit <= 0.03928f ? unit / 12.92f : (float) Math.pow((unit + 0.055) / 1.055, 2.4);
    }

    static int shade(String getter, int original) {
        return switch (getter) {
            case "getActiveFill" -> 100;
            case "getErrorFill" -> 700;
            case "getFg", "getFill", "getFillOnly" -> foregroundShade(original);
            default -> 0; // Includes getWarnFill: keep stock power-saving yellow.
        };
    }
}
