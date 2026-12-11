package dev.astra.nothingaccenticons;

import java.util.Map;

public final class PointsColorsTest {
    public static void main(String[] args) {
        int active = 0x99eeeeee, track = 0x55404040, accent = 0xffb8d95a;
        for (int day : new int[]{0xff221919, 0xff191c1e, 0x80221919}) {
            check(PointsColors.active(day, 0xff524343, 100) == WidgetTint.apply(day, 0xff524343),
                    "Native active day dots follow the icon foreground and preserve alpha");
        }
        // The progress paint is the active role in every tone: this palette is #f1f0f7 at night
        // and #1a1b20 in the day theme, and the launcher foreground follows the same theme.
        check(PointsColors.active(0xff1a1b20, accent, 100) == WidgetTint.apply(0xff1a1b20, accent),
                "Day-theme neutral progress becomes the accent");
        for (int edge : new int[]{0xff000000, 0xffffffff}) {
            for (int brightness : new int[]{50, 100, 150}) {
                check(PointsColors.track(0xffc5c7c9, 0xff221919, edge, brightness, 60)
                                != PointsColors.active(0xff221919, edge, brightness),
                        "Extreme day accents retain distinct active and inactive dots");
            }
        }
        check(PointsColors.active(0xffd6ddf8, accent, 100) == WidgetTint.apply(0xffd6ddf8, accent),
                "Cooled theme neutral progress becomes the accent");
        check(PointsColors.active(0xffffedec, 0xffffdad9, 100) == 0xffffdad9,
                "Observed native night dots use the icon accent at neutral brightness");
        check(PointsColors.active(0x80ffedec, 0xffffdad9, 100) == 0x80ffdad9,
                "Native night dots retain their alpha");
        check(PointsColors.active(active, accent, 100) == WidgetTint.apply(active, accent), "Default keeps existing accent coloring");
        check(PointsColors.track(track, active, accent, 100, 0) == track, "Default track stays native");
        check(PointsColors.active(0xffd71921, accent, 150) == 0xffd71921, "Threshold red stays exact");
        check(PointsColors.track(0xffd71921, active, accent, 150, 60) == 0xffd71921, "Semantic track stays exact");
        for (int brightness = 50; brightness <= 150; brightness++) {
            for (int visibility = 0; visibility <= 60; visibility++) {
                int a = PointsColors.active(active, accent, brightness);
                int t = PointsColors.track(track, active, accent, brightness, visibility);
                check(a >>> 24 == active >>> 24 && t >>> 24 == track >>> 24, "Original alpha survives extremes");
                check((a & 0xffffff) != (t & 0xffffff), "Active and inactive do not merge");
            }
        }
        check(PointsColors.active(0x00eeeeee, accent, 150) == 0x00eeeeee, "Transparent color stays untouched");
        check(PointsColors.track(0xff404040, active, 0xff404040, 100, 60) != 0xff404040,
                "A custom accent equal to native track must not merge both roles");
        check(PointsColors.track(0xff202020, active, 0xff404040, 50, 0) != 0xff202020,
                "Dimming must not merge with native track even with visibility zero");
        int dimmed = PointsColors.active(0xffffedec, 0xffffd8d7, 50);
        int dimTrack = PointsColors.track(0xff382e2e, 0xffffedec, 0xffffd8d7, 50, 60);
        check((dimTrack & 255) < (dimmed & 255), "Native night dots: inactive must not become brighter at minimum brightness");
        int dayProgress = 0xff191c1e, dayTrack = 0xffc5c7c9;
        for (int brightness : new int[]{50, 100, 150}) {
            check((PointsColors.track(dayTrack, dayProgress, accent, brightness, 60) & 255)
                    > (PointsColors.active(dayProgress, accent, brightness) & 255), "Day track remains lighter than native dark progress");
        }
        check(PointsColors.brightness(Map.of()) == 100 && PointsColors.visibility(Map.of()) == 0, "Legacy defaults");
        var disabled = ColorSettings.from(Map.of("enabled", "false", PointsColors.BRIGHTNESS, "150", PointsColors.VISIBILITY, "60"));
        check(!disabled.anyWidgetEnabled(), "Master off disables appearance path too");
        check(!ColorSettings.from(Map.of("widget_screentime", "stock")).widgetEnabled(WidgetKinds.Kind.SCREEN_TIME), "Stock skips appearance");
        check(ColorSettings.from(Map.of("widget_other", "stock", "widget_screentime", "accent")).widgetEnabled(WidgetKinds.Kind.SCREEN_TIME), "Explicit screen-time setting overrides old OTHER");
        for (ColorPreset preset : ColorPreset.BUILT_IN) {
            var reset = preset.settings(Map.of(PointsColors.BRIGHTNESS, "150", PointsColors.VISIBILITY, "60"));
            check(PointsColors.brightness(reset) == 100 && PointsColors.visibility(reset) == 0, "Preset resets appearance");
        }
        check(PointsColors.active(active, 0xffabcdef, 100) != PointsColors.active(active, accent, 100), "Live palette is not cached into paint");
        check(ApplyTargets.changed(Map.of("enabled", "false"), Map.of("enabled", "false", PointsColors.VISIBILITY, "60")) == 0, "No appearance restart while disabled");
        check(ApplyTargets.changed(Map.of(PointsColors.VISIBILITY, "60"), Map.of()) == ApplyTargets.LAUNCHER, "Reset appearance applies too");
        for (String invalid : new String[]{"49", "151", "NaN", "1.5", "", "999999999999"}) {
            try { PointsColors.brightness(Map.of(PointsColors.BRIGHTNESS, invalid)); throw new AssertionError("Reject " + invalid); }
            catch (IllegalArgumentException expected) { }
        }
        for (String invalid : new String[]{"-1", "61", "bad"}) {
            try { PointsColors.visibility(Map.of(PointsColors.VISIBILITY, invalid)); throw new AssertionError("Reject " + invalid); }
            catch (IllegalArgumentException expected) { }
        }
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.screentime.provider.ScreenTimeProvider") == WidgetKinds.Kind.SCREEN_TIME, "Screen time has own category");
        var old = ColorSettings.from(Map.of("widget_other", "stock"));
        check(!old.widgetEnabled(WidgetKinds.Kind.SCREEN_TIME), "Screen time inherits old OTHER preference");
        check(ApplyTargets.changed(Map.of(), Map.of(PointsColors.BRIGHTNESS, "120")) == ApplyTargets.LAUNCHER, "Brightness applies only launcher");
        check(ApplyTargets.changed(Map.of(), Map.of(PointsColors.BRIGHTNESS, "100", PointsColors.VISIBILITY, "0")) == 0, "Explicit defaults cause no restart");
        System.out.println("PointsColors: all checks passed");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
