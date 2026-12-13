package dev.astra.nothingaccenticons;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;

final class SettingsDocument {
    static String encode(Map<String, String> values) throws Exception {
        validate(values);
        return new JSONObject().put("version", 1).put("settings", new JSONObject(values)).toString(2);
    }

    static Map<String, String> decode(String text) throws Exception {
        if (text.length() > 32768) throw new IllegalArgumentException(Messages.get("settings_too_large"));
        JSONObject root = new JSONObject(text);
        if (root.getInt("version") != 1) throw new IllegalArgumentException(Messages.get("settings_version"));
        JSONObject settings = root.getJSONObject("settings");
        Map<String, String> values = new HashMap<>();
        var keys = settings.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            if (!(settings.get(key) instanceof String)) throw new IllegalArgumentException(Messages.get("settings_string", key));
            values.put(key, settings.getString(key));
        }
        validate(values);
        return values;
    }

    static void validate(Map<String, String> values) {
        Set<String> allowed = new HashSet<>(Set.of("enabled", "global", "seed", "style", "overrides"));
        for (ColorSettings.Group group : ColorSettings.Group.values()) allowed.add(group.key);
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) allowed.add(kind.key);
        allowed.add(PointsColors.BRIGHTNESS);
        allowed.add(PointsColors.VISIBILITY);
        allowed.add(ColorSettings.WORK_BADGE);
        if (!allowed.containsAll(values.keySet())) throw new IllegalArgumentException(Messages.get("settings_unknown"));
        if (!Set.of("show", "hide").contains(values.getOrDefault(ColorSettings.WORK_BADGE, "show"))) {
            throw new IllegalArgumentException(Messages.get("settings_work_badge"));
        }
        if (!Set.of("true", "false").contains(values.getOrDefault("enabled", "true"))) {
            throw new IllegalArgumentException(Messages.get("settings_master"));
        }
        ColorSettings.from(values);
        ColorSettings.parseColor(values.getOrDefault("seed", "#d3ee83"));
        if (!Set.of(PaletteController.STYLES).contains(values.getOrDefault("style", "TONAL_SPOT"))) {
            throw new IllegalArgumentException(Messages.get("settings_style"));
        }
        PaletteCommands.parseOverrides(values.getOrDefault("overrides", ""));
    }
}
