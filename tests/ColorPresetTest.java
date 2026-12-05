package dev.astra.nothingaccenticons;

import java.util.Map;

public final class ColorPresetTest {
    public static void main(String[] args) {
        for (ColorPreset preset : ColorPreset.BUILT_IN) {
            var values = preset.settings(Map.of("icons", "stock", "global", "#00ff00", "widget_photo", "stock", "widget_weather", "#ff0000"));
            ColorSettings parsed = ColorSettings.from(values);
            check(values.get("global").equals("accent"), "A preset follows the generated palette, not a stale literal");
            for (ColorSettings.Group group : ColorSettings.Group.values()) {
                check(parsed.enabled(group), "Preset enables supported elements");
                check(parsed.color(group, 0xff123456) == 0xff123456, "All elements follow the current system palette");
            }
            check(values.get("seed").equals(preset.seed()), "Preset supplies the system seed");
            ColorSettings.parseColor(preset.seed());
            for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) {
                check(parsed.widgetEnabled(kind), "Applying a preset resets hidden disabled widget overrides");
                int expected = kind == WidgetKinds.Kind.CALENDAR || kind == WidgetKinds.Kind.SCREEN_TIME
                        ? 0xffabcdef : 0xff123456;
                check(parsed.widgetColor(kind, 0xff123456, 0xffabcdef) == expected,
                        "Calendar and screen-time follow launcher foreground; other types keep the system accent");
            }
        }
        check(ColorPreset.BUILT_IN.size() >= 8, "Basic colors include the main color directions");
        check(ColorPreset.BUILT_IN.stream().anyMatch(preset -> preset.name().equals("Каштан")), "Brown direction");
        check(ColorPreset.BUILT_IN.stream().anyMatch(preset -> preset.name().equals("Роза")), "Pink direction");
        check(ColorPreset.BUILT_IN.stream().map(ColorPreset::seed).distinct().count() == ColorPreset.BUILT_IN.size(), "Distinct built-in sources");
        System.out.println("ColorPreset: all checks passed");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
