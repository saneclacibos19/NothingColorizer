package dev.astra.nothingaccenticons;

import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

final class PaletteDocumentDeviceTest {
    static void run() throws Exception {
        Map<String, String> settings = Map.of("seed", "#0077ff", "style", "TONAL_SPOT",
                "lock_alarm", "stock", "widget_clocks", "#112233");
        var migrated = PaletteDocument.decode(SettingsDocument.encode(settings));
        check(migrated.settings().equals(settings), "Legacy settings preserved exactly");
        check(migrated.source().equals(new PaletteSource(List.of(0xff0077ff))), "Legacy seed becomes single source");
        check(PaletteDocument.decode(SettingsDocument.encode(Map.of())).source().colors().equals(List.of(0xffd3ee83)), "Legacy default seed");
        for (var colors : List.of(List.of(0xff0077ff), List.of(0xff000000, 0xffffffff, 0xffe65b50))) {
            var document = new PaletteDocument(settings, new PaletteSource(colors));
            String encoded = PaletteDocument.encode(document);
            check(PaletteDocument.decode(encoded).equals(document), "Exact version 2 roundtrip");
            check(!encoded.contains("apply_commands") && !encoded.contains("palette_journal"), "No operational data");
            JSONObject root = new JSONObject(encoded);
            root.put("version", 99); rejects(root.toString());
            root.put("version", "2"); rejects(root.toString());
            root.put("version", 2.5); rejects(root.toString());
            root.put("version", 2);
            root.put("source", new JSONObject().put("kind", "triple").put("colors", new JSONArray().put("#0077ff")));
            rejects(root.toString());
        }
        String valid = PaletteDocument.encode(migrated);
        for (String invalid : new String[]{"", "{}", " ".repeat(32769),
                valid.replace("#0077ff", "#800077ff"), valid.replace("single", "unknown"),
                new JSONObject(valid).put("apply_commands", "restart").toString(),
                new JSONObject(valid).put("source", new JSONObject().put("kind", "single").put("colors", new JSONArray().put(42))).toString(),
                new JSONObject(valid).put("settings", new JSONObject().put("rootCommand", "id")).toString()}) rejects(invalid);
        try { migrated.settings().put("seed", "#ffffff"); throw new AssertionError("Mutable document"); }
        catch (UnsupportedOperationException expected) { }
    }
    private static void rejects(String text) throws Exception {
        try { PaletteDocument.decode(text); throw new AssertionError("Invalid palette document accepted"); }
        catch (IllegalArgumentException | org.json.JSONException expected) { }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
