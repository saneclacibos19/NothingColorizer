package dev.astra.nothingaccenticons;

import java.util.Map;

/** Immutable process-start snapshot. No preference reads in drawing callbacks. */
final class ColorSettings {
    enum Group {
        ICONS("icons", "Иконки приложений"), FOLDERS("folders", "Точечные обложки папок"),
        EMOJI("emoji", "Эмодзи-обложки папок"), WIDGETS("widgets", "Виджеты: текст и графика"),
        QS("qs", "Активные плитки шторки"), HEADER("header", "Заголовок шторки"),
        STATUS("status", "Значки статус-бара"), BATTERY("battery", "Батарея"),
        BRIGHTNESS("brightness", "Шкала яркости"), VOLUME("volume", "Панель громкости"),
        NAVIGATION("navigation", "Жестовая полоска лаунчера"),
        LOCK_CLOCK("lock_clock", "Часы"), LOCK_DATE("lock_date", "Дата"),
        LOCK_FINGERPRINT("lock_fingerprint", "Сообщения сканера отпечатка"),
        LOCK_ALARM("lock_alarm", "Будильник"), LOCK_CHARGING("lock_charging", "Надпись зарядки"),
        NOTIFICATION_DOT("notification_dot", "Точки уведомлений на иконках"),
        LOCK_UNLOCK("lock_unlock", "Подсказка разблокировки"),
        LOCK_PADLOCK("lock_padlock", "Замочек блокировки"),
        LOCK_RING("lock_ring", "Кольцо отпечатка · блокировка и AOD"),
        LOCK_SCANNING("lock_scanning", "Точки при нажатии на отпечаток");
        final String key, title;
        Group(String key, String title) { this.key = key; this.title = title; }
    }

    /** Theme families a row can follow instead of the accent; keys are stored in settings. */
    enum ThemeRole {
        PRIMARY("primary", "Первичный"), SECONDARY("secondary", "Вторичный"),
        TERTIARY("tertiary", "Третичный"), NEUTRAL1("neutral1", "Нейтральный 1"),
        NEUTRAL2("neutral2", "Нейтральный 2");
        final String key, title;
        ThemeRole(String key, String title) { this.key = key; this.title = title; }

        /** The role behind a stored mode, or null when the mode is not a theme role. */
        static ThemeRole of(String mode) {
            if (mode == null || !mode.startsWith("theme:")) return null;
            String key = mode.substring(6);
            for (ThemeRole role : values()) if (role.key.equals(key)) return role;
            return null;
        }
    }

    /** Launcher display preference, not a colour: hides the work-profile badge on app icons. */
    static final String WORK_BADGE = "work_badge";

    private final boolean[] enabled = new boolean[Group.values().length];
    private final Integer[] colors = new Integer[Group.values().length];
    private final ThemeRole[] roles = new ThemeRole[Group.values().length];
    private final ThemeRole[] widgetRoles = new ThemeRole[WidgetKinds.Kind.values().length];
    private final boolean[] widgetEnabled = new boolean[WidgetKinds.Kind.values().length];
    private final Integer[] widgetColors = new Integer[WidgetKinds.Kind.values().length];
    private int pointsBrightness, pointsVisibility;
    private boolean hideWorkBadge;

    /**
     * Draft mutation: "All elements at once" repaints every element, so per-element choices
     * (groups, widget kinds and the legacy shared widget key) are dropped and follow it again.
     */
    static void setGlobal(Map<String, String> values, String mode) {
        values.put("global", mode);
        for (Group group : Group.values()) values.remove(group.key);
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) values.remove(kind.key);
        values.remove("widgets");
    }

    static ColorSettings from(Map<String, String> values) {
        ColorSettings result = new ColorSettings();
        result.pointsBrightness = PointsColors.brightness(values);
        result.pointsVisibility = PointsColors.visibility(values);
        result.hideWorkBadge = "hide".equals(values.get(WORK_BADGE));
        boolean master = !"false".equals(values.get("enabled"));
        String global = values.getOrDefault("global", "accent");
        if (parseRole(global) == null && !global.equals("accent")) parseColor(global);
        for (Group group : Group.values()) {
            String mode = values.getOrDefault(group.key, "global");
            result.enabled[group.ordinal()] = master && !mode.equals("stock");
            if (mode.equals("global")) mode = global;
            ThemeRole role = parseRole(mode);
            result.roles[group.ordinal()] = role;
            if (role == null && !mode.equals("stock") && !mode.equals("accent")) {
                result.colors[group.ordinal()] = parseColor(mode);
            }
        }
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) {
            String mode = WidgetKinds.mode(values, kind);
            result.widgetEnabled[kind.ordinal()] = master && !mode.equals("stock");
            if (mode.equals("global")) mode = global;
            ThemeRole role = parseRole(mode);
            result.widgetRoles[kind.ordinal()] = role;
            if (role == null && !mode.equals("stock") && !mode.equals("accent")) {
                result.widgetColors[kind.ordinal()] = parseColor(mode);
            }
        }
        return result;
    }

    /** Strict for saved settings: a theme token that names no role is invalid. */
    private static ThemeRole parseRole(String mode) {
        ThemeRole role = ThemeRole.of(mode);
        if (role == null && mode.startsWith("theme:")) throw new IllegalArgumentException(Messages.get("unknown_role"));
        return role;
    }

    boolean enabled(Group group) { return enabled[group.ordinal()]; }
    /** True when the row has a colour of its own, rather than the live accent or a theme family. */
    boolean custom(Group group) { return colors[group.ordinal()] != null; }
    boolean hideWorkBadge() { return hideWorkBadge; }
    /** A theme role keeps the live accent here; the Android side resolves the role's tone. */
    int color(Group group, int systemAccent) {
        Integer custom = colors[group.ordinal()];
        return custom == null ? systemAccent : custom;
    }
    ThemeRole role(Group group) { return roles[group.ordinal()]; }

    boolean widgetEnabled(WidgetKinds.Kind kind) { return kind != null && widgetEnabled[kind.ordinal()]; }
    ThemeRole widgetRole(WidgetKinds.Kind kind) { return kind == null ? null : widgetRoles[kind.ordinal()]; }
    int pointsBrightness() { return pointsBrightness; }
    int pointsVisibility() { return pointsVisibility; }
    boolean anyWidgetEnabled() {
        for (boolean enabled : widgetEnabled) if (enabled) return true;
        return false;
    }
    int widgetColor(WidgetKinds.Kind kind, int systemAccent, int launcherForeground) {
        Integer custom = widgetColors[kind.ordinal()];
        if (custom != null) return custom;
        return kind == WidgetKinds.Kind.CALENDAR || kind == WidgetKinds.Kind.SCREEN_TIME
                ? launcherForeground : systemAccent;
    }

    static int parseColor(String value) {
        if (value == null || !value.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException(Messages.get("color_format"));
        }
        return 0xff000000 | Integer.parseInt(value.substring(1), 16);
    }
}
