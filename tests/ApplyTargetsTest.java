package dev.astra.nothingaccenticons;

import java.util.Map;

public final class ApplyTargetsTest {
    public static void main(String[] args) {
        check(ApplyTargets.changed(Map.of(), Map.of()) == 0, "No-op save must not restart anything");
        for (String key : new String[]{"lock_clock", "lock_date", "lock_fingerprint", "lock_ring", "lock_scanning", "lock_unlock", "lock_alarm", "lock_charging"}) {
            check(ApplyTargets.changed(Map.of(), Map.of(key, "#0077ff")) == ApplyTargets.SYSTEM_UI,
                    "Lockscreen only restarts SystemUI: " + key);
            check(ApplyTargets.changed(Map.of(key, "#0077ff"), Map.of(key, "stock")) == ApplyTargets.SYSTEM_UI,
                    "Stock restores lockscreen: " + key);
        }
        check(ApplyTargets.changed(Map.of(), Map.of("widget_weather", "#ff0000")) == ApplyTargets.LAUNCHER, "Weather only restarts launcher");
        check(ApplyTargets.changed(Map.of(), Map.of("widget_photo", "stock")) == ApplyTargets.LAUNCHER, "Photo off must restore native objects");
        check(ApplyTargets.changed(Map.of(), Map.of("icons", "stock")) == ApplyTargets.LAUNCHER, "Icon changes");
        check(ApplyTargets.changed(Map.of(), Map.of("volume", "#ff0000")) == ApplyTargets.SYSTEM_UI, "Volume only restarts SystemUI");
        check(ApplyTargets.changed(Map.of(), Map.of("global", "#ff0000")) == 3, "Global changes affect both");
        check(ApplyTargets.changed(Map.of(), Map.of("enabled", "false")) == 3, "Master off removes all existing tints");
        check(ApplyTargets.changed(Map.of("enabled", "false"), Map.of("enabled", "false", "widget_weather", "#ff0000")) == 0,
                "Changes while disabled need no restart");
        check(ApplyTargets.changed(Map.of(), Map.of("widget_weather", "global")) == 0, "New explicit default equals inherited default");
        check(ApplyTargets.changed(Map.of(), Map.of("seed", "#ff0000", "style", "VIBRANT")) == 0, "Native theme updates already have their own events");
        check(ApplyTargets.changed(Map.of(), Map.of(ColorSettings.WORK_BADGE, "hide")) == ApplyTargets.LAUNCHER,
                "The badge only restarts the launcher");
        check(ApplyTargets.changed(Map.of("enabled", "false"), Map.of("enabled", "false", ColorSettings.WORK_BADGE, "hide"))
                == ApplyTargets.LAUNCHER, "The badge applies with the master switch off");
        check(!ApplyTargets.commandKey(ApplyTargets.SYSTEM_UI, 0).equals(ApplyTargets.commandKey(ApplyTargets.SYSTEM_UI, 11)),
                "Applying in owner profile must not restart another user's SystemUI");
        check(ApplyTargets.userIdForUid(10385) == 0 && ApplyTargets.userIdForUid(1110385) == 11, "Use actual caller profile, not a fixed owner user");
        ApplyToken token = new ApplyToken("old");
        check(!token.accept("old"), "Do not replay request on process startup");
        check(!token.accept(null) && !token.accept(""), "Ignore absent requests");
        check(token.accept("new"), "Accept one new explicit apply request");
        check(!token.accept("new") && !token.accept("newer"), "Only schedule one restart while pending");
        check(!new ApplyToken("newer").accept("newer"), "Restarted process must not enter a restart loop");
        System.out.println("ApplyTargets: all checks passed");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
