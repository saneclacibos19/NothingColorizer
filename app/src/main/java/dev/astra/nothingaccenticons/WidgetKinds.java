package dev.astra.nothingaccenticons;

final class WidgetKinds {
    enum Kind {
        CLOCKS("widget_clocks", "Часы"), WEATHER("widget_weather", "Погода"),
        PHOTO("widget_photo", "Фото"), CALENDAR("widget_calendar", "Календарь"),
        FITNESS("widget_fitness", "Шаги и активность"), BATTERY("widget_battery", "Заряд устройств"),
        MUSIC("widget_music", "Музыка"), NEWS("widget_news", "Новости"),
        COMPASS("widget_compass", "Компас"), RECORDER("widget_recorder", "Диктофон"),
        SCREEN_TIME("widget_screentime", "Экранное время"),
        OTHER("widget_other", "Другие поддерживаемые виджеты");
        final String key, title;
        Kind(String key, String title) { this.key = key; this.title = title; }
    }

    static Kind provider(String pkg, String className) {
        if (!WidgetTint.isWidgetPackage(pkg)) return null;
        if ("com.nothing.weather".equals(pkg)) return Kind.WEATHER;
        if ("com.nothing.soundrecorder".equals(pkg)) return Kind.RECORDER;
        if (className == null) return Kind.OTHER;
        if (className.startsWith("com.nothing.hearthstone.clock.")) return Kind.CLOCKS;
        if (className.startsWith("com.nothing.hearthstone.photo.")) return Kind.PHOTO;
        if (className.startsWith("com.nothing.hearthstone.date.")) return Kind.CALENDAR;
        if (className.startsWith("com.nothing.hearthstone.pedometer.")) return Kind.FITNESS;
        if (className.startsWith("com.nothing.hearthstone.screentime.")) return Kind.SCREEN_TIME;
        if (className.startsWith("com.nothing.hearthstone.battery.")) return Kind.BATTERY;
        if (className.startsWith("com.nothing.hearthstone.mediaplayer.")
                || className.startsWith("com.nothing.hearthstone.scenemusic.")) return Kind.MUSIC;
        if (className.startsWith("com.nothing.hearthstone.news.")) return Kind.NEWS;
        if (className.startsWith("com.nothing.hearthstone.compass.")) return Kind.COMPASS;
        return Kind.OTHER;
    }

    static String mode(java.util.Map<String, ?> values, Kind kind) {
        Object value = values.get(kind.key);
        if (value == null && kind == Kind.SCREEN_TIME) value = values.get(Kind.OTHER.key);
        String mode = value == null ? "inherit" : value.toString();
        return mode.equals("inherit") ? java.util.Objects.toString(values.get("widgets"), "global") : mode;
    }

    /** Shared common_* colors must stay native until a view's actual owner is known. */
    static Kind resource(String name) {
        if (name == null) return null;
        if (name.startsWith("com.nothing.weather:color/")) return Kind.WEATHER;
        String prefix = "com.nothing.hearthstone:color/";
        if (!name.startsWith(prefix)) return null;
        String entry = name.substring(prefix.length());
        if (entry.startsWith("analog_clock_") || entry.startsWith("digital_clock_")
                || entry.startsWith("world_clock_")) return Kind.CLOCKS;
        if (entry.startsWith("date_")) return Kind.CALENDAR;
        if (entry.startsWith("battery_")) return Kind.BATTERY;
        if (entry.startsWith("pedometer_")) return Kind.FITNESS;
        if (entry.startsWith("compass_")) return Kind.COMPASS;
        return null;
    }
}
