package dev.astra.nothingaccenticons;

import java.util.Map;

public final class ColorSettingsTest {
    public static void main(String[] args) {
        ColorSettings defaults = ColorSettings.from(Map.of());
        for (String key : new String[]{"lock_clock", "lock_date", "lock_fingerprint", "lock_alarm", "lock_charging"}) {
            ColorSettings.Group target = java.util.Arrays.stream(ColorSettings.Group.values())
                    .filter(group -> group.key.equals(key)).findFirst().orElseThrow();
            check(ColorSettings.from(Map.of(key, "#0077ff")).color(target, 7) == 0xff0077ff,
                    "Lockscreen override: " + key);
            check(!ColorSettings.from(Map.of(key, "stock")).enabled(target), "Lockscreen stock: " + key);
            check(ColorSettings.from(Map.of("global", "#112233", key, "accent")).color(target, 9) == 9,
                    "Lockscreen accent bypasses global HEX: " + key);
        }
        for (ColorSettings.Group group : ColorSettings.Group.values()) {
            check(defaults.enabled(group), "Preserve working default: " + group);
            check(defaults.color(group, 0xff123456) == 0xff123456, "Follow live palette");
        }
        // The "Все элементы сразу" panel: one colour for every element that follows the global mode.
        java.util.Map<String, String> globalDraft = new java.util.HashMap<>(Map.of(
                "global", "theme:primary", "status", "theme:secondary", "header", "theme:secondary",
                "battery", "#abcdef", "icons", "stock", "widget_clocks", "theme:tertiary",
                "widgets", "#445566", "work_badge", "hide"));
        ColorSettings.setGlobal(globalDraft, "theme:tertiary");
        for (ColorSettings.Group group : ColorSettings.Group.values()) {
            check(!globalDraft.containsKey(group.key), "Global selection drops element override: " + group.key);
        }
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) {
            check(!globalDraft.containsKey(kind.key), "Global selection drops widget override: " + kind);
        }
        check(!globalDraft.containsKey("widgets"), "Global selection drops legacy widget override");
        check("hide".equals(globalDraft.get(ColorSettings.WORK_BADGE)), "Keep the work badge preference");
        ColorSettings globalApplied = ColorSettings.from(globalDraft);
        for (ColorSettings.Group group : ColorSettings.Group.values()) {
            check(globalApplied.role(group) == ColorSettings.ThemeRole.TERTIARY,
                    "Global role reaches every element after selection: " + group);
        }
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) {
            check(globalApplied.widgetRole(kind) == ColorSettings.ThemeRole.TERTIARY,
                    "Global role reaches every widget after selection: " + kind);
        }
        ColorSettings shared = ColorSettings.from(Map.of("global", "#ffdcc5"));
        for (ColorSettings.Group group : ColorSettings.Group.values()) {
            check(shared.color(group, 0xff00ff00) == 0xffffdcc5, "Global colour reaches every element: " + group);
        }
        ColorSettings custom = ColorSettings.from(Map.of("global", "#112233", "icons", "global",
                "battery", "stock", "volume", "#abcdef", "folders", "accent"));
        check(custom.color(ColorSettings.Group.ICONS, 7) == 0xff112233, "Global custom color");
        check(custom.color(ColorSettings.Group.VOLUME, 7) == 0xffabcdef, "Individual override wins");
        check(custom.color(ColorSettings.Group.FOLDERS, 7) == 7, "Individual live accent bypasses global");
        check(!custom.enabled(ColorSettings.Group.BATTERY), "Stock means don't recolor");
        for (ColorSettings.Group group : ColorSettings.Group.values()) {
            check(!ColorSettings.from(Map.of("enabled", "false")).enabled(group), "Master off");
        }
        for (String invalid : new String[]{"red", "#123", "#ffffffff", "#12345g", "#112233;id"}) {
            try { ColorSettings.parseColor(invalid); throw new AssertionError("Accepted " + invalid); }
            catch (IllegalArgumentException expected) { }
        }
        try { ColorSettings.from(Map.of("icons", "garbage")); throw new AssertionError("Invalid mode"); }
        catch (IllegalArgumentException expected) { }
        check(ColorSettings.parseColor("#000000") == 0xff000000, "Black is a valid override");
        var widgets = ColorSettings.from(Map.of("global", "#112233", "widgets", "#445566",
                "widget_photo", "stock", "widget_weather", "#aabbcc", "widget_clocks", "accent"));
        check(!widgets.widgetEnabled(WidgetKinds.Kind.PHOTO), "Photo can retain native coloring");
        check(widgets.widgetColor(WidgetKinds.Kind.WEATHER, 7, 9) == 0xffaabbcc, "Weather has its own color");
        check(widgets.widgetColor(WidgetKinds.Kind.CLOCKS, 7, 9) == 7, "Clocks can follow live system accent");
        check(widgets.widgetColor(WidgetKinds.Kind.FITNESS, 7, 9) == 0xff445566, "Old widget settings remain compatible");
        // Theme roles: a row follows a colour family; the Android side resolves its tone.
        ColorSettings themed = ColorSettings.from(Map.of("global", "theme:secondary", "battery", "theme:neutral1",
                "widget_clocks", "theme:tertiary"));
        for (ColorSettings.Group group : ColorSettings.Group.values()) {
            check(themed.role(group) == (group == ColorSettings.Group.BATTERY
                    ? ColorSettings.ThemeRole.NEUTRAL1 : ColorSettings.ThemeRole.SECONDARY),
                    "Global role reaches inheriting rows: " + group);
        }
        check(themed.color(ColorSettings.Group.ICONS, 7) == 7, "A role keeps the live accent for tone resolution");
        check(themed.widgetRole(WidgetKinds.Kind.CLOCKS) == ColorSettings.ThemeRole.TERTIARY, "Widget role wins");
        check(themed.widgetColor(WidgetKinds.Kind.CLOCKS, 7, 9) == 7, "Widget role keeps the live accent");
        check(themed.widgetRole(WidgetKinds.Kind.WEATHER) == ColorSettings.ThemeRole.SECONDARY,
                "Unset widget kinds inherit the global role");
        check(ColorSettings.ThemeRole.of("theme:primary") == ColorSettings.ThemeRole.PRIMARY
                && ColorSettings.ThemeRole.of("accent") == null, "Only theme tokens name a role");
        try { ColorSettings.from(Map.of("icons", "theme:bogus")); throw new AssertionError("Unknown role"); }
        catch (IllegalArgumentException expected) { }
        try { ColorSettings.from(Map.of("global", "theme:")); throw new AssertionError("Empty role"); }
        catch (IllegalArgumentException expected) { }
        ColorSettings calendar = ColorSettings.from(Map.of("widget_calendar", "accent"));
        check(calendar.widgetColor(WidgetKinds.Kind.CALENDAR, 0xffffdad9, 0xff524343) == 0xff524343,
                "Day calendar uses the launcher foreground, not the pale night accent");
        check(calendar.widgetColor(WidgetKinds.Kind.CALENDAR, 0xffffdad9, 0xffffdad9) == 0xffffdad9,
                "Night calendar retains the existing shared accent");
        check(calendar.widgetColor(WidgetKinds.Kind.SCREEN_TIME, 0xffffdad9, 0xff524343) == 0xff524343,
                "Day screen-time uses the same live foreground as icons");
        check(ColorSettings.from(Map.of("widget_screentime", "#0077ff"))
                .widgetColor(WidgetKinds.Kind.SCREEN_TIME, 7, 9) == 0xff0077ff,
                "Screen-time custom color wins over live foreground");
        ColorSettings customCalendar = ColorSettings.from(Map.of("widget_calendar", "#0077ff"));
        check(customCalendar.widgetColor(WidgetKinds.Kind.CALENDAR, 7, 9) == 0xff0077ff,
                "Calendar override wins over both system sources");
        ColorSettings globalCalendar = ColorSettings.from(Map.of("global", "#61cfff"));
        check(globalCalendar.widgetColor(WidgetKinds.Kind.CALENDAR, 7, 9) == 0xff61cfff,
                "Calendar retains the custom global color");
        check(!ColorSettings.from(Map.of("widget_calendar", "stock")).widgetEnabled(WidgetKinds.Kind.CALENDAR),
                "Stock calendar stays outside our processing");
        check(!ColorSettings.from(Map.of("enabled", "false")).widgetEnabled(WidgetKinds.Kind.CALENDAR),
                "Master off still disables the calendar");
        var overrides = ColorSettings.from(Map.of("widgets", "stock", "widget_clocks", "#ffffff"));
        check(overrides.widgetEnabled(WidgetKinds.Kind.CLOCKS) && overrides.anyWidgetEnabled(), "Explicit type can override old default-off");
        check(!overrides.widgetEnabled(WidgetKinds.Kind.WEATHER), "Unspecified types inherit old default-off");
        check(!ColorSettings.from(Map.of("enabled", "false", "widget_clocks", "#ffffff")).anyWidgetEnabled(), "Master off disables all widget paths");
        try { ColorSettings.from(Map.of("widget_photo", "bad")); throw new AssertionError("Invalid widget color"); }
        catch (IllegalArgumentException expected) { }
        check(!ColorSettings.from(Map.of()).hideWorkBadge(), "The work badge is shown by default");
        check(ColorSettings.from(Map.of(ColorSettings.WORK_BADGE, "hide")).hideWorkBadge(), "Hide the work badge");
        check(!ColorSettings.from(Map.of(ColorSettings.WORK_BADGE, "show")).hideWorkBadge(), "Show the work badge");
        check(ColorSettings.from(Map.of("enabled", "false", ColorSettings.WORK_BADGE, "hide")).hideWorkBadge(),
                "The badge is a display preference, independent of the master switch");
        check(ColorSettings.from(Map.of("battery", "#112233")).custom(ColorSettings.Group.BATTERY),
                "An own colour is custom");
        check(!ColorSettings.from(Map.of("battery", "theme:primary")).custom(ColorSettings.Group.BATTERY),
                "A theme family is not a custom colour");
        check(!ColorSettings.from(Map.of()).custom(ColorSettings.Group.STATUS), "The live accent is not custom");
        System.out.println("ColorSettings: all checks passed");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
