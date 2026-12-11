package dev.astra.nothingaccenticons;

import java.util.Set;
import java.util.Locale;

final class WidgetTint {
    private static final String WIDGETS = "com.nothing.hearthstone:color/";
    private static final String WEATHER = "com.nothing.weather:color/";
    private static final String[] EXCLUDED_FIELDS = {
            "background", "bg", "shadow", "border", "photo", "album", "cover",
            "thumbnail", "avatar", "artwork", "preview"
    };
    private static final Set<String> CONTENT = Set.of(
            "analog_clock_bold_hour_color", "analog_clock_bold_minute_color",
            "analog_clock_scale_dial_color", "analog_clock_scale_hour_color",
            "analog_clock_scale_hour_color_simple", "analog_clock_scale_minute_color",
            "analog_clock_scale_minute_color_simple", "common_simple_text_color",
            "common_text_color_bold", "common_text_color_normal", "digital_clock_text_color",
            "world_clock_city_color", "world_clock_text_color", "date_date_text_color",
            "date_contact_text_color", "battery_text_color", "battery_device_primary_color",
            "battery_device_secondary_color", "battery_preview_primary_color",
            "battery_preview_secondary_color", "battery_small_preview_primary_color",
            "battery_small_preview_secondary_color", "pedometer_text_color",
            "pedometer_person_dot_color", "pedometer_walking_circle_color", "pedometer_group_icon_color",
            "compass_font_color");
    private static final Set<String> WEATHER_CONTENT = Set.of(
            "widget_text_color", "widget_icon_color", "widget_icon_fill_color",
            "widget_rectangle_low_temp_txt_color", "widget_sunset_line_color",
            "widget_sunset_line_revert_color");

    static boolean shouldTint(String name, int color) {
        if (name == null || !isLightNeutral(color)) return false;
        return (name.startsWith(WIDGETS) && CONTENT.contains(name.substring(WIDGETS.length())))
                || (name.startsWith(WEATHER) && WEATHER_CONTENT.contains(name.substring(WEATHER.length())));
    }

    static boolean shouldTintText(WidgetKinds.Kind kind, int color) {
        if (isLightNeutral(color)) return true;
        if (kind != WidgetKinds.Kind.CALENDAR || (color >>> 24) == 0) return false;
        int rgb = color & 0x00ffffff;
        return rgb == 0x00221919 || rgb == 0x00191c1e;
    }

    /**
     * Chroma allowance for a themed neutral. Iconify's warm themes resolve "white" to about
     * #feeee4, and the themed Tokyo Night palette used here resolves it to #d6ddf8 (34), so a
     * tighter bound leaves dot-matrix widgets and their text uncoloured. Saturated pastels stay
     * well above it: the accent #ffdcc5 is 58 and the warm warning #fff3c8 is 55.
     */
    static final int NEUTRAL_CHROMA = 40;

    static boolean isLightNeutral(int color) {
        if ((color >>> 24) == 0) return false;
        int red = (color >> 16) & 255, green = (color >> 8) & 255, blue = color & 255;
        int min = Math.min(red, Math.min(green, blue));
        int max = Math.max(red, Math.max(green, blue));
        // Native Nothing calendar text and screen-time dots use this warm off-white.
        return (color & 0x00ffffff) == 0x00ffedec || min >= 180 && max - min <= NEUTRAL_CHROMA;
    }

    static boolean isWidgetPackage(String pkg) {
        return "com.nothing.hearthstone".equals(pkg) || "com.nothing.weather".equals(pkg)
                || "com.nothing.thirdparty".equals(pkg) || "com.nothing.cardservice".equals(pkg)
                || "com.nothing.camera".equals(pkg) || "com.nothing.soundrecorder".equals(pkg);
    }

    /** False for views that show photos, covers or backgrounds, which must keep their own colors. */
    static boolean isForegroundField(String name) {
        if (name.equals("startup_cover")) return true; // Media widget's note, not album artwork.
        String lower = name.toLowerCase(Locale.ROOT);
        for (String excluded : EXCLUDED_FIELDS) {
            if (lower.contains(excluded)) return false;
        }
        return true;
    }

    static int apply(int original, int accent) {
        return (original & 0xff000000) | (accent & 0x00ffffff);
    }

    /** Slightly darker tone of the same colour: a container that reads as a step of the tile. */
    static int darken(int color, int percent) {
        return (color & 0xff000000)
                | (((color >> 16) & 255) * percent / 100 << 16)
                | (((color >> 8) & 255) * percent / 100 << 8)
                | ((color & 255) * percent / 100);
    }

    static int shade(int original, int accent) {
        int brightness = Math.max((original >> 16) & 255, Math.max((original >> 8) & 255, original & 255));
        return (original & 0xff000000) | (((accent >> 16) & 255) * brightness / 255 << 16)
                | (((accent >> 8) & 255) * brightness / 255 << 8) | ((accent & 255) * brightness / 255);
    }

    static boolean isNeutralGlyph(int[] pixels) {
        boolean visible = false;
        for (int color : pixels) {
            if ((color >>> 24) < 128) continue;
            int red = (color >> 16) & 255, green = (color >> 8) & 255, blue = color & 255;
            int min = Math.min(red, Math.min(green, blue));
            int max = Math.max(red, Math.max(green, blue));
            if (max - min > NEUTRAL_CHROMA) return false;
            visible |= min >= 100;
        }
        return visible;
    }
}
