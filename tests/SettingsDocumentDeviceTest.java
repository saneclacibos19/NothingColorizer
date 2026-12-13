package dev.astra.nothingaccenticons;

import java.util.Map;

public final class SettingsDocumentDeviceTest {
    public static void main(String[] args) throws Exception {
        Map<String, String> original = Map.of("global", "#112233", "battery", "stock",
                "emoji", "#abcdef", "seed", "#123456", "style", "VIBRANT",
                "overrides", "accent1_100=#334455\nneutral1_900=#000000",
                "widget_clocks", "#aa0000", "widget_photo", "stock", "widget_weather", "accent",
                ColorSettings.WORK_BADGE, "hide");
        check(SettingsDocument.decode(SettingsDocument.encode(original)).equals(original), "Exact settings roundtrip");
        Map<String, String> appearance = Map.of("widget_screentime", "#b8d95a", PointsColors.BRIGHTNESS, "150", PointsColors.VISIBILITY, "60");
        check(SettingsDocument.decode(SettingsDocument.encode(appearance)).equals(appearance), "Appearance roundtrip");
        for (String invalid : new String[]{
                "{}", "{\"version\":2,\"settings\":{}}",
                "{\"version\":1,\"settings\":{\"widget_screentime_brightness\":\"151\"}}",
                "{\"version\":1,\"settings\":{\"widget_screentime_track\":\"61\"}}",
                "{\"version\":1,\"settings\":{\"widget_screentime_track\":\"-1\"}}",
                "{\"version\":1,\"settings\":{\"global\":\"#112233;id\"}}",
                "{\"version\":1,\"settings\":{\"enabled\":true}}",
                "{\"version\":1,\"settings\":{\"enabled\":\"maybe\"}}",
                "{\"version\":1,\"settings\":{\"rootCommand\":\"id\"}}",
                "{\"version\":1,\"settings\":{\"style\":\"VIBRANT;id\"}}",
                "{\"version\":1,\"settings\":{\"work_badge\":\"maybe\"}}",
                "{\"version\":1,\"settings\":{\"widget_clocks\":\"bad\"}}",
                "{\"version\":1,\"settings\":{\"widget_unknown\":\"stock\"}}",
                "{\"version\":1,\"settings\":{\"overrides\":\"accent4_100=#ffffff\"}}",
                " ".repeat(32769)}) {
            boolean rejected = false;
            try { SettingsDocument.decode(invalid); }
            catch (Exception expected) { rejected = true; }
            check(rejected, "Reject malformed or unsafe settings");
        }
        check(SettingsDocument.decode(SettingsDocument.encode(Map.of())).isEmpty(), "Empty settings restore defaults");
        System.out.println("SettingsDocument: widget appearance roundtrip and 14 invalid input checks passed");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
