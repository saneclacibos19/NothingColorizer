package dev.astra.nothingaccenticons;

public final class ForegroundTintTest {
    public static void main(String[] args) {
        String prefix = "com.nothing.launcher:color/";
        String foreground = prefix + "mono_nothing_foreground_color";
        int original = 0xffedece1;
        int accent = 0xffd3ee83;
        check(ForegroundTint.apply(foreground, original, accent) == accent,
                "Foreground must follow the theme");
        int background = 0xff151610;
        check(ForegroundTint.apply(prefix + "mono_nothing_background_color", background, accent)
                == background, "Background must stay unchanged");
        for (String resource : new String[]{null, "", prefix + "mono_color_foreground_color",
                "other.pack:color/mono_nothing_foreground_color"}) {
            check(ForegroundTint.apply(resource, original, accent) == original,
                    "Leave unrelated colors and packs unchanged: " + resource);
        }
        int nextAccent = 0xff83c7ee;
        check(ForegroundTint.apply(foreground, original, nextAccent) == nextAccent,
                "Do not cache the first theme color");
        check(ForegroundTint.apply(foreground, original, 0xff43551a) == 0xff43551a,
                "Respect the light theme's darker foreground too");
        for (String dot : new String[]{"notification_dot_color_dark", "notification_dot_color_light"}) {
            check(ForegroundTint.isNotificationDot(prefix + dot), "Notification dot resource: " + dot);
        }
        for (String resource : new String[]{null, "", prefix + "mono_nothing_foreground_color",
                "android:color/system_accent3_100", prefix + "notification_dot_color"}) {
            check(!ForegroundTint.isNotificationDot(resource),
                    "Leave other dot colors untouched: " + resource);
        }
        System.out.println("ForegroundTint: all checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
