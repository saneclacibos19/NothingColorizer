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

    private final boolean[] enabled = new boolean[Group.values().length];
    private final Integer[] colors = new Integer[Group.values().length];
    private final boolean[] widgetEnabled = new boolean[WidgetKinds.Kind.values().length];
    private final Integer[] widgetColors = new Integer[WidgetKinds.Kind.values().length];
    private int pointsBrightness, pointsVisibility;

    static ColorSettings from(Map<String, String> values) {
        ColorSettings result = new ColorSettings();
        result.pointsBrightness = PointsColors.brightness(values);
        result.pointsVisibility = PointsColors.visibility(values);
        boolean master = !"false".equals(values.get("enabled"));
        String global = values.getOrDefault("global", "accent");
        if (!global.equals("accent")) parseColor(global);
        for (Group group : Group.values()) {
            String mode = values.getOrDefault(group.key, "global");
            result.enabled[group.ordinal()] = master && !mode.equals("stock");
            if (mode.equals("global")) mode = global;
            if (!mode.equals("stock") && !mode.equals("accent")) {
                result.colors[group.ordinal()] = parseColor(mode);
            }
        }
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) {
            String mode = WidgetKinds.mode(values, kind);
            result.widgetEnabled[kind.ordinal()] = master && !mode.equals("stock");
            if (mode.equals("global")) mode = global;
            if (!mode.equals("stock") && !mode.equals("accent")) {
                result.widgetColors[kind.ordinal()] = parseColor(mode);
            }
        }
        return result;
    }

    boolean enabled(Group group) { return enabled[group.ordinal()]; }
    int color(Group group, int systemAccent) {
        Integer custom = colors[group.ordinal()];
        return custom == null ? systemAccent : custom;
    }

    boolean widgetEnabled(WidgetKinds.Kind kind) { return kind != null && widgetEnabled[kind.ordinal()]; }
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
            throw new IllegalArgumentException("Цвет должен иметь вид #RRGGBB");
        }
        return 0xff000000 | Integer.parseInt(value.substring(1), 16);
    }
}
