package dev.astra.nothingaccenticons;

import static dev.astra.nothingaccenticons.WidgetKinds.Kind.*;

public final class WidgetKindsTest {
    public static void main(String[] args) {
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.clock.provider.AnalogWidgetProvider") == CLOCKS, "Analog clock");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.clock.provider.WorldWidgetProvider") == CLOCKS, "World clock");
        check(WidgetKinds.provider("com.nothing.weather", "anything") == WEATHER, "Weather provider");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.photo.provider.PhotoWidgetCircleProvider") == PHOTO, "Photo provider");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.date.provider.DateProvider") == CALENDAR, "Date widget");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.pedometer.WidgetWeeklyStreakProvider") == FITNESS, "All step counter variants");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.battery.business.BatteryProvider") == BATTERY, "Widget battery, not status bar");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.scenemusic.provider.FocusMusicProvider") == MUSIC, "Scene music");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.mediaplayer.business.MediaPlayerProvider") == MUSIC, "Media player");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.news.provider.NewsReporterProvider") == NEWS, "News");
        check(WidgetKinds.provider("com.nothing.soundrecorder", "Recorder") == RECORDER, "Recorder");
        check(WidgetKinds.provider("com.nothing.hearthstone", "com.nothing.hearthstone.compass.CompassProvider") == COMPASS, "Compass");
        check(WidgetKinds.provider("com.nothing.hearthstone", "Unknown") == OTHER, "Unknown Nothing widget");
        check(WidgetKinds.provider("another.app", "com.nothing.hearthstone.clock.Fake") == null, "Do not tint unrelated apps");
        check(WidgetKinds.resource("com.nothing.hearthstone:color/digital_clock_text_color") == CLOCKS, "Specific resource belongs to clock");
        check(WidgetKinds.resource("com.nothing.hearthstone:color/date_date_text_color") == CALENDAR, "Specific date resource");
        check(WidgetKinds.resource("com.nothing.weather:color/widget_text_color") == WEATHER, "Weather text");
        check(WidgetKinds.resource("com.nothing.hearthstone:color/common_simple_text_color") == null,
                "Shared resource has no owner: defer until actual widget draw, otherwise disabled widgets are still tinted");
        check(WidgetKinds.resource(null) == null, "Absent resource");
        check(WidgetKinds.resource("other:color/digital_clock_text_color") == null, "Exact resource package");
        System.out.println("WidgetKinds: all checks passed");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
