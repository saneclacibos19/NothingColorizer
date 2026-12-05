package dev.astra.nothingaccenticons;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

record ColorPreset(String name, String seed, String style) {
    static final List<ColorPreset> BUILT_IN = List.of(
            new ColorPreset("Лайм", "#b8d95a", "TONAL_SPOT"),
            new ColorPreset("Океан", "#4285f4", "VIBRANT"),
            new ColorPreset("Коралл", "#e85d4a", "TONAL_SPOT"),
            new ColorPreset("Ирис", "#aa82d8", "EXPRESSIVE"),
            new ColorPreset("Янтарь", "#f6b84b", "TONAL_SPOT"),
            new ColorPreset("Моно", "#808080", "MONOCHROMATIC"),
            new ColorPreset("Каштан", "#9a6849", "TONAL_SPOT"),
            new ColorPreset("Роза", "#e88fb5", "TONAL_SPOT"));

    Map<String, String> settings(Map<String, String> source) {
        Map<String, String> result = new HashMap<>(source);
        result.put("global", "accent");
        result.put("enabled", "true");
        result.put("seed", seed);
        result.put("style", style);
        for (ColorSettings.Group group : ColorSettings.Group.values()) result.put(group.key, "global");
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) result.put(kind.key, "global");
        result.remove(PointsColors.BRIGHTNESS);
        result.remove(PointsColors.VISIBILITY);
        return result;
    }
}
