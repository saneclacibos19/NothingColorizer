package dev.astra.nothingaccenticons;

import java.util.Map;
import java.util.Objects;

final class ApplyTargets {
    static final int LAUNCHER = 1, SYSTEM_UI = 2;

    static int userIdForUid(int uid) {
        if (uid < 0) throw new IllegalArgumentException("Invalid UID");
        return uid / 100000; // AOSP UserHandle.PER_USER_RANGE; the named constant is hidden from app SDKs.
    }

    static String commandKey(int target, int userId) {
        if (userId < 0 || target != LAUNCHER && target != SYSTEM_UI) throw new IllegalArgumentException("Invalid apply target");
        return (target == LAUNCHER ? "launcher_" : "systemui_") + userId;
    }

    static int changed(Map<String, ?> before, Map<String, String> after) {
        String oldEnabled = value(before, "enabled", "true"), newEnabled = value(after, "enabled", "true");
        if (!oldEnabled.equals(newEnabled)) return LAUNCHER | SYSTEM_UI;
        if (newEnabled.equals("false")) return 0;
        if (!value(before, "global", "accent").equals(value(after, "global", "accent"))) return LAUNCHER | SYSTEM_UI;
        int result = 0;
        for (ColorSettings.Group group : ColorSettings.Group.values()) {
            if (value(before, group.key, "global").equals(value(after, group.key, "global"))) continue;
            result |= switch (group) {
                case QS, HEADER, STATUS, BATTERY, BRIGHTNESS, VOLUME, LOCK_CLOCK, LOCK_DATE, LOCK_FINGERPRINT,
                        LOCK_ALARM, LOCK_CHARGING, LOCK_UNLOCK, LOCK_PADLOCK, LOCK_RING, LOCK_SCANNING -> SYSTEM_UI;
                default -> LAUNCHER;
            };
        }
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) {
            if (!WidgetKinds.mode(before, kind).equals(WidgetKinds.mode(after, kind))) result |= LAUNCHER;
        }
        if (!value(before, PointsColors.BRIGHTNESS, "100").equals(value(after, PointsColors.BRIGHTNESS, "100"))
                || !value(before, PointsColors.VISIBILITY, "0").equals(value(after, PointsColors.VISIBILITY, "0"))) result |= LAUNCHER;
        return result;
    }

    private static String value(Map<String, ?> values, String key, String fallback) {
        return Objects.toString(values.get(key), fallback);
    }
}
