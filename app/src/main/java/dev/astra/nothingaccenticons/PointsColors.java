package dev.astra.nothingaccenticons;

import java.util.Map;

/** Role-specific RGB adjustments; never an alpha or whole-card filter. */
final class PointsColors {
    static final String BRIGHTNESS = "widget_screentime_brightness";
    static final String VISIBILITY = "widget_screentime_track";

    static int brightness(Map<String, String> values) { return number(values, BRIGHTNESS, 100, 50, 150); }
    static int visibility(Map<String, String> values) { return number(values, VISIBILITY, 0, 0, 60); }
    private static int number(Map<String, String> values, String key, int fallback, int min, int max) {
        String text = values.get(key);
        if (text == null) return fallback;
        try {
            int value = Integer.parseInt(text);
            if (value >= min && value <= max) return value;
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException(Messages.get("points_invalid", key));
    }

    static int active(int original, int accent, int brightness) {
        if (!neutral(original)) return original;
        // The progress paint is the active role whatever tone the theme gives it: the current
        // palette uses #f1f0f7 at night and #1a1b20 in the day theme, so brightness is no test.
        int base = WidgetTint.apply(original, accent);
        int result = original & 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= Math.min(255, ((base >>> shift) & 255) * brightness / 100) << shift;
        }
        return result;
    }

    static int track(int original, int progress, int accent, int brightness, int visibility) {
        if (brightness == 100 && visibility == 0 || !neutral(original) || !neutral(progress)) return original;
        int target = active(progress, accent, brightness);
        int result = original & 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = (original >>> shift) & 255, to = (target >>> shift) & 255;
            result |= (from + (to - from) * visibility / 100) << shift;
        }
        int gap = 0, peak = 0, floor = 255;
        for (int shift = 0; shift <= 16; shift += 8) {
            int channel = (target >>> shift) & 255;
            peak = Math.max(peak, channel);
            floor = Math.min(floor, channel);
            gap = Math.max(gap, Math.abs(channel - ((result >>> shift) & 255)));
        }
        if (gap < 32) {
            // Keep a role gap even when the chosen accent matches the native inactive dots.
            boolean darkerTrack = (progress & 0xffffff) > (original & 0xffffff);
            int offset = darkerTrack && peak >= 32 || floor > 223 ? -48 : 48;
            result = original & 0xff000000;
            for (int shift = 0; shift <= 16; shift += 8) {
                int channel = (target >>> shift) & 255;
                result |= Math.max(0, Math.min(255, channel + offset)) << shift;
            }
        }
        return result;
    }

    private static boolean neutral(int color) {
        int r = (color >>> 16) & 255, g = (color >>> 8) & 255, b = color & 255;
        return color >>> 24 != 0
                && Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= WidgetTint.NEUTRAL_CHROMA;
    }
}
