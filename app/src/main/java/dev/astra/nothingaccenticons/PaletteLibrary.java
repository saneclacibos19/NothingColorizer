package dev.astra.nothingaccenticons;

import android.util.AtomicFile;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

/** App-private samples only; no active-palette references or remote preferences. */
final class PaletteLibrary {
    // AtomicFile does not lock. Share a lock across repository instances in this app process.
    private static final Object LOCK = new Object();
    private static final int MAX_BYTES = 1024 * 1024;
    private static final String BACKUP = "nothing_colorizer_backup";
    private static final String COLLECTION = "nothing_accent_collection";
    private final AtomicFile file;

    record Entry(String id, String name, PaletteDocument document) {
        Entry {
            if (id == null || id.isBlank() || id.length() > 128) throw new IllegalArgumentException(Messages.get("entry_id"));
            if (name == null || name.isBlank() || name.length() > 256) throw new IllegalArgumentException(Messages.get("entry_name"));
            Objects.requireNonNull(document);
        }
    }
    private record State(List<Entry> entries, boolean migrated) { }

    PaletteLibrary(File path) { file = new AtomicFile(path); }

    List<Entry> entries() throws Exception { synchronized (LOCK) { return read().entries; } }

    List<Entry> previewEntries(Map<String, String> legacy) throws Exception {
        synchronized (LOCK) { return withLegacy(read(), legacy).entries; }
    }

    /** Active element settings plus every collection, so one file restores both. */
    String exportBackup(Map<String, String> settings) throws Exception {
        synchronized (LOCK) {
            return new JSONObject().put("version", 1).put("kind", BACKUP)
                    .put("settings", new JSONObject(settings))
                    .put("entries", encodeEntries(read().entries)).toString(2);
        }
    }

    /** Empty settings mean an older collection-only file, which import still accepts. */
    record Backup(Map<String, String> settings, List<Entry> entries) { }

    static Backup decodeBackup(String text) throws Exception {
        if (text.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) throw new IOException(Messages.get("file_too_large"));
        JSONObject root = new JSONObject(text);
        if (COLLECTION.equals(root.opt("kind"))) {
            return new Backup(Map.of(), decodeCollection(text));
        }
        requireKeys(root, Set.of("version", "kind", "settings", "entries"));
        if (!BACKUP.equals(root.get("kind"))) throw new IllegalArgumentException(Messages.get("backup_kind"));
        Map<String, String> settings = SettingsDocument.decode(new JSONObject()
                .put("version", 1).put("settings", root.getJSONObject("settings")).toString());
        return new Backup(settings, decodeEntries(root.getJSONArray("entries")));
    }

    static List<Entry> decodeCollection(String text) throws Exception {
        JSONObject root = new JSONObject(text);
        requireKeys(root, Set.of("version", "kind", "entries"));
        if (!COLLECTION.equals(root.get("kind"))) throw new IllegalArgumentException(Messages.get("collection_kind"));
        return decodeEntries(root.getJSONArray("entries"));
    }

    private static List<Entry> decodeEntries(JSONArray array) throws Exception {
        var entries = new ArrayList<Entry>();
        var ids = new HashSet<String>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            requireKeys(item, Set.of("id", "name", "palette"));
            if (!(item.get("id") instanceof String id) || !(item.get("name") instanceof String name)) {
                throw new IllegalArgumentException(Messages.get("collection_entry"));
            }
            if (!ids.add(id)) throw new IllegalArgumentException(Messages.get("collection_duplicate"));
            entries.add(new Entry(id, name, PaletteDocument.decode(item.getJSONObject("palette").toString())));
        }
        return List.copyOf(entries);
    }

    void merge(List<Entry> incoming) throws Exception {
        List<Entry> snapshot = List.copyOf(incoming);
        synchronized (LOCK) {
            State state = read();
            var entries = new ArrayList<>(state.entries);
            var ids = new HashSet<String>();
            var samples = new HashSet<Map.Entry<String, PaletteDocument>>();
            for (Entry entry : entries) {
                ids.add(entry.id); samples.add(Map.entry(entry.name, entry.document));
            }
            for (Entry entry : snapshot) {
                if (!samples.add(Map.entry(entry.name, entry.document))) continue;
                String id = ids.contains(entry.id) ? UUID.randomUUID().toString() : entry.id;
                ids.add(id);
                entries.add(new Entry(id, entry.name, entry.document));
            }
            if (entries.size() != state.entries.size()) write(new State(entries, state.migrated));
        }
    }

    Entry add(String name, PaletteDocument document) throws Exception {
        synchronized (LOCK) {
            State state = read();
            var entries = new ArrayList<>(state.entries);
            Entry entry = new Entry(UUID.randomUUID().toString(), name, document);
            entries.add(entry);
            write(new State(entries, state.migrated));
            return entry;
        }
    }

    void edit(String id, String name, PaletteDocument document) throws Exception {
        synchronized (LOCK) {
            State state = read();
            var entries = new ArrayList<>(state.entries);
            int index = index(entries, id);
            entries.set(index, new Entry(id, name, document));
            write(new State(entries, state.migrated));
        }
    }

    void delete(String id) throws Exception {
        synchronized (LOCK) {
            State state = read();
            var entries = new ArrayList<>(state.entries);
            entries.remove(index(entries, id));
            write(new State(entries, state.migrated));
        }
    }

    void migrateLegacy(Map<String, String> documents) throws Exception {
        synchronized (LOCK) {
            State state = read();
            if (state.migrated) return;
            // Keep legacy preferences intact; the marker prevents deleted imports reappearing.
            write(withLegacy(state, documents));
        }
    }

    private static State withLegacy(State state, Map<String, String> documents) throws Exception {
        if (state.migrated) return state;
        var entries = new ArrayList<>(state.entries);
        for (String name : documents.keySet().stream().sorted().toList()) {
            String id = "legacy-" + UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
            entries.add(new Entry(id, name, PaletteDocument.decode(documents.get(name))));
        }
        return new State(List.copyOf(entries), true);
    }

    private State read() throws Exception {
        byte[] bytes;
        try (var input = file.openRead()) {
            bytes = input.readNBytes(MAX_BYTES + 1);
        } catch (FileNotFoundException missing) {
            if (file.getBaseFile().exists()) throw missing;
            return new State(List.of(), false);
        }
        if (bytes.length > MAX_BYTES) throw new IOException(Messages.get("collection_too_large"));
        return decodeLocal(new JSONObject(new String(bytes, StandardCharsets.UTF_8)));
    }

    private static State decodeLocal(JSONObject root) throws Exception {
        if (!(root.get("version") instanceof Integer version) || version != 1
                || !(root.get("legacy_imported") instanceof Boolean migrated)) {
            throw new IllegalArgumentException(Messages.get("collection_format"));
        }
        requireKeys(root, Set.of("version", "legacy_imported", "entries"));
        return new State(decodeEntries(root.getJSONArray("entries")), migrated);
    }

    private void write(State state) throws Exception {
        byte[] bytes = new JSONObject().put("version", 1).put("legacy_imported", state.migrated)
                .put("entries", encodeEntries(state.entries)).toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_BYTES) throw new IOException(Messages.get("collection_too_large"));
        FileOutputStream output = null;
        try {
            output = file.startWrite();
            output.write(bytes);
            file.finishWrite(output);
        } catch (IOException | RuntimeException error) {
            if (output != null) file.failWrite(output);
            throw error;
        }
        if (!read().equals(new State(List.copyOf(state.entries), state.migrated))) {
            throw new IOException(Messages.get("collection_unconfirmed"));
        }
    }

    private static JSONArray encodeEntries(List<Entry> entries) throws Exception {
        JSONArray result = new JSONArray();
        for (Entry entry : entries) result.put(new JSONObject().put("id", entry.id).put("name", entry.name)
                .put("palette", new JSONObject(PaletteDocument.encode(entry.document))));
        return result;
    }

    private static int index(List<Entry> entries, String id) {
        for (int i = 0; i < entries.size(); i++) if (entries.get(i).id.equals(id)) return i;
        throw new IllegalArgumentException(Messages.get("entry_missing"));
    }

    private static void requireKeys(JSONObject object, Set<String> keys) {
        if (object.length() != keys.size()) throw new IllegalArgumentException(Messages.get("collection_fields"));
        var names = object.keys();
        while (names.hasNext()) if (!keys.contains(names.next())) throw new IllegalArgumentException(Messages.get("collection_unknown"));
    }
}
