package dev.astra.nothingaccenticons;

import android.util.Log;
import io.github.libxposed.api.XposedModule;
import java.util.HashMap;
import java.util.Map;

final class TintSettings {
    static final String PREFS = "colors";
    private static ColorSettings snapshot = ColorSettings.from(Map.of());
    private static android.content.Context paletteContext;
    private static int launcherForeground;

    static void attach(android.app.Application application) {
        paletteContext = application;
        launcherForeground = "com.nothing.launcher".equals(application.getPackageName())
                ? application.getResources().getIdentifier("mono_color_foreground_color", "color", "com.nothing.launcher") : 0;
    }

    static int accent(android.content.res.Resources fallback, int shade, android.content.res.Resources.Theme theme) {
        android.content.Context host = paletteContext;
        return host == null ? AccentColors.resolve(fallback, shade, theme) : AccentColors.resolve(host, shade);
    }

    static void load(XposedModule module) {
        try {
            Map<String, String> values = new HashMap<>();
            module.getRemotePreferences(PREFS).getAll().forEach((key, value) -> {
                if (value instanceof String text) values.put(key, text);
            });
            snapshot = ColorSettings.from(values);
        } catch (RuntimeException error) {
            module.log(Log.ERROR, "NothingAccentIcons", "Settings unavailable; using 0.4.3 defaults", error);
        }
    }

    static boolean enabled(ColorSettings.Group group) { return snapshot.enabled(group); }
    static boolean hideWorkBadge() { return snapshot.hideWorkBadge(); }
    /** Own colour, else a theme role at the requested tone, else the accent the caller resolved. */
    static int color(ColorSettings.Group group, int accent, int shade) {
        ColorSettings.ThemeRole role = snapshot.role(group);
        android.content.Context host = paletteContext;
        int themed = role == null || host == null ? 0 : AccentColors.role(host, shade, role);
        return themed == 0 ? snapshot.color(group, accent) : themed;
    }
    /**
     * Status bar surfaces sit on whatever background the caller reported, so the colour is bounded
     * to a legible tone there. Iconify BASIC resolves every tone to one colour, so this cannot be
     * left to the accent or the theme role. The tone parameter is one of the two accent resources.
     */
    static int adaptiveColor(ColorSettings.Group group, int accent, int resource) {
        int tone = resource == android.R.color.system_accent1_100 ? 100 : 700;
        return StatusBarColors.legible(color(group, accent, resource), tone);
    }
    static boolean widgetEnabled(WidgetKinds.Kind kind) { return snapshot.widgetEnabled(kind); }
    static boolean anyWidgetEnabled() { return snapshot.anyWidgetEnabled(); }
    static int pointsBrightness() { return snapshot.pointsBrightness(); }
    static int pointsVisibility() { return snapshot.pointsVisibility(); }
    static int launcherForeground(int fallback) {
        android.content.Context host = paletteContext;
        if (host == null || launcherForeground == 0) return fallback;
        int basic = AccentColors.basic(host.getResources(), host.getTheme());
        return basic != 0 ? basic : host.getColor(launcherForeground);
    }
    static int widgetColor(WidgetKinds.Kind kind, int accent) {
        ColorSettings.ThemeRole role = snapshot.widgetRole(kind);
        android.content.Context host = paletteContext;
        int themed = role == null || host == null ? 0
                : AccentColors.role(host, android.R.color.system_accent1_100, role);
        int color = themed == 0 ? accent : themed;
        // A role replaces the launcher foreground too: the dots must not fall back to it.
        int foreground = themed == 0
                && (kind == WidgetKinds.Kind.CALENDAR || kind == WidgetKinds.Kind.SCREEN_TIME)
                ? launcherForeground(color) : color;
        return snapshot.widgetColor(kind, color, foreground);
    }
}
