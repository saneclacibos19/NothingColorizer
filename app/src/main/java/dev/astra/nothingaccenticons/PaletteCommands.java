package dev.astra.nothingaccenticons;

import java.util.LinkedHashMap;
import java.util.Map;

final class PaletteCommands {
    static Map<String, Integer> parseOverrides(String text) {
        if (text.length() > 6000) throw new IllegalArgumentException("Слишком много оттенков");
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String line : text.split("\\R")) {
            if (line.isBlank()) continue;
            String[] parts = line.trim().split("=", -1);
            if (parts.length != 2 || !parts[0].matches("(?:accent[123]|neutral[12])_(?:0|10|50|100|200|300|400|500|600|700|800|900|1000)")) {
                throw new IllegalArgumentException("Оттенок: accent1_100=#RRGGBB (accent1/2/3, neutral1/2)");
            }
            if (result.put(parts[0], ColorSettings.parseColor(parts[1])) != null) {
                throw new IllegalArgumentException("Повторный оттенок: " + parts[0]);
            }
        }
        return result;
    }

    static String overlayXml(Map<String, Integer> overrides) {
        StringBuilder xml = new StringBuilder("<overlay>");
        overrides.forEach((name, color) -> {
            // Validate even non-UI callers before any root command is constructed.
            parseOverrides(name + "=" + String.format(java.util.Locale.ROOT, "#%06x", color & 0xffffff));
            xml.append("<item target=\"color/system_").append(name).append("\" value=\"")
                    .append(String.format(java.util.Locale.ROOT, "0x%08x", color)).append("\" />");
        });
        return xml.append("</overlay>").toString();
    }

    static String quote(String value) { return "'" + value.replace("'", "'\\''") + "'"; }
}
