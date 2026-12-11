package dev.astra.nothingaccenticons;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Versioned palette sample; decoding is pure and never publishes settings or applies colors. */
record PaletteDocument(Map<String, String> settings, PaletteSource source) {
    PaletteDocument {
        settings = Map.copyOf(settings);
        SettingsDocument.validate(settings);
        Objects.requireNonNull(source);
    }

    static String encode(PaletteDocument document) throws Exception {
        JSONArray colors = new JSONArray();
        for (int color : document.source.colors()) {
            colors.put(String.format(Locale.ROOT, "#%06x", color & 0xffffff));
        }
        String text = new JSONObject().put("version", 2)
                .put("settings", new JSONObject(document.settings))
                .put("source", new JSONObject().put("kind", document.source.isTriple() ? "triple" : "single")
                        .put("colors", colors)).toString(2);
        if (text.length() > 32768) throw new IllegalArgumentException(Messages.get("palette_too_large"));
        return text;
    }

    static PaletteDocument decode(String text) throws Exception {
        if (text.length() > 32768) throw new IllegalArgumentException(Messages.get("palette_too_large"));
        JSONObject root = new JSONObject(text);
        Object version = root.get("version");
        if (!(version instanceof Integer)) throw new IllegalArgumentException(Messages.get("palette_version_int"));
        if ((int) version == 1) {
            Map<String, String> settings = SettingsDocument.decode(text);
            return new PaletteDocument(settings, new PaletteSource(java.util.List.of(
                    ColorSettings.parseColor(settings.getOrDefault("seed", "#d3ee83")))));
        }
        if ((int) version != 2) throw new IllegalArgumentException(Messages.get("palette_version"));
        requireKeys(root, Set.of("version", "settings", "source"));
        JSONObject source = root.getJSONObject("source");
        requireKeys(source, Set.of("kind", "colors"));
        Object kind = source.get("kind");
        if (!Set.of("single", "triple").contains(kind)) throw new IllegalArgumentException(Messages.get("palette_kind"));
        JSONArray colors = source.getJSONArray("colors");
        if (colors.length() != (kind.equals("single") ? 1 : 3)) throw new IllegalArgumentException(Messages.get("palette_colors"));
        var values = new ArrayList<Integer>();
        for (int index = 0; index < colors.length(); index++) {
            Object value = colors.get(index);
            if (!(value instanceof String hex) || !hex.matches("#[0-9a-fA-F]{6}")) {
                throw new IllegalArgumentException(Messages.get("palette_hex"));
            }
            values.add(ColorSettings.parseColor(hex));
        }
        Map<String, String> settings = SettingsDocument.decode(new JSONObject().put("version", 1)
                .put("settings", root.getJSONObject("settings")).toString());
        return new PaletteDocument(settings, new PaletteSource(values));
    }

    private static void requireKeys(JSONObject object, Set<String> allowed) {
        if (object.length() != allowed.size()) throw new IllegalArgumentException(Messages.get("palette_fields"));
        var keys = object.keys();
        while (keys.hasNext()) if (!allowed.contains(keys.next())) throw new IllegalArgumentException(Messages.get("palette_unknown"));
    }
}
