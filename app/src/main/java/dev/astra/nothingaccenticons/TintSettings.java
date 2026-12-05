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
    static int color(ColorSettings.Group group, int accent) { return snapshot.color(group, accent); }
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
        int foreground = kind == WidgetKinds.Kind.CALENDAR || kind == WidgetKinds.Kind.SCREEN_TIME
                ? launcherForeground(accent) : accent;
        return snapshot.widgetColor(kind, accent, foreground);
    }
}
