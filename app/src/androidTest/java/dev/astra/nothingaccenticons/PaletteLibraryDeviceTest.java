package dev.astra.nothingaccenticons;

import android.content.Context;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

final class PaletteLibraryDeviceTest {
    static void run(Context context) throws Exception {
        File file = new File(context.getCacheDir(), "palette-library-test-" + java.util.UUID.randomUUID() + ".json");
        PaletteLibrary library = new PaletteLibrary(file);
        try {
            var single = PaletteDocument.decode(SettingsDocument.encode(Map.of("seed", "#0077ff")));
            var triple = new PaletteDocument(Map.of("seed", "#0077ff"), new PaletteSource(List.of(0xff000000, 0xffffffff, 0xffe65b50)));
            check(library.entries().isEmpty(), "New collection empty");
            var legacyDocuments = Map.of("Старая тема", SettingsDocument.encode(Map.of("seed", "#112233")));
            var preview = library.previewEntries(legacyDocuments);
            check(preview.size() == 1 && !file.exists(), "Legacy collection can be displayed without writing or migrating on every screen render");
            library.migrateLegacy(Map.of("Старая тема", SettingsDocument.encode(Map.of("seed", "#112233"))));
            check(library.entries().equals(preview), "Visible legacy IDs remain stable after migration");
            var old = library.entries().get(0);
            check(old.name().equals("Старая тема") && old.document().source().colors().get(0) == 0xff112233, "Legacy theme retained");
            library.migrateLegacy(Map.of("Другая", "invalid"));
            check(library.entries().size() == 1, "Migration runs once");
            var first = library.add("Океан", single);
            var second = library.add("Тройка", triple);
            check(library.entries().stream().map(PaletteLibrary.Entry::id).toList().equals(List.of(old.id(), first.id(), second.id())), "Stable order");
            library.edit(first.id(), "Новый океан", triple);
            check(library.entries().get(1).document().equals(triple), "Single and triple share one collection");
            check(first.document().equals(single), "Editing does not mutate earlier active snapshot");
            var reopened = new PaletteLibrary(file);
            check(reopened.entries().equals(library.entries()), "Restart preserves order, IDs and documents");
            reopened.delete(old.id());
            reopened.migrateLegacy(Map.of("Старая тема", SettingsDocument.encode(Map.of("seed", "#112233"))));
            check(reopened.entries().size() == 2, "Deleted migrated item never resurrects");
            String backup = reopened.exportBackup(Map.of("global", "theme:primary", "icons", "#112233"));
            var restored = PaletteLibrary.decodeBackup(backup);
            check(restored.settings().equals(Map.of("global", "theme:primary", "icons", "#112233")),
                    "Backup carries the active element settings");
            check(restored.entries().equals(reopened.entries()), "Backup roundtrip includes IDs/order/settings/source");
            var imported = restored.entries();
            reopened.merge(imported);
            check(reopened.entries().size() == 2, "Repeated import is a no-op");
            var conflict = new PaletteLibrary.Entry(imported.get(0).id(), "Conflicting variant", single);
            reopened.merge(List.of(conflict));
            check(reopened.entries().size() == 3 && reopened.entries().get(0).equals(imported.get(0)), "ID collision never overwrites existing sample");
            reopened.merge(List.of(conflict));
            check(reopened.entries().size() == 3, "Repeated conflicting import does not duplicate content");
            byte[] beforeInvalidImport = Files.readAllBytes(file.toPath());
            try { reopened.merge(PaletteLibrary.decodeBackup("{}").entries()); throw new AssertionError("Bad backup accepted"); }
            catch (org.json.JSONException | IllegalArgumentException expected) { }
            check(java.util.Arrays.equals(beforeInvalidImport, Files.readAllBytes(file.toPath())), "Invalid import changes nothing");
            byte[] before = Files.readAllBytes(file.toPath());
            try { reopened.edit("missing", "Name", single); throw new AssertionError("Unknown edit accepted"); }
            catch (IllegalArgumentException expected) { }
            check(java.util.Arrays.equals(before, Files.readAllBytes(file.toPath())), "Rejected operation leaves disk unchanged");
            File blockedNew = new File(file.getPath() + ".new");
            check(blockedNew.mkdir(), "Prepare failed write");
            File blocker = new File(blockedNew, "blocker");
            check(blocker.createNewFile(), "Prevent AtomicFile removing blocked directory");
            try {
                try { reopened.add("Unwritable", single); throw new AssertionError("Failed write reported success"); }
                catch (java.io.IOException expected) { }
                check(java.util.Arrays.equals(before, Files.readAllBytes(file.toPath())), "I/O failure preserves prior collection");
            } finally {
                check(blocker.delete(), "Remove test-only blocker");
                check(blockedNew.delete(), "Remove test-only blocked path");
            }
            android.util.AtomicFile atomic = new android.util.AtomicFile(file);
            var failedWrite = atomic.startWrite(); failedWrite.write("broken".getBytes(StandardCharsets.UTF_8)); atomic.failWrite(failedWrite);
            check(reopened.entries().size() == 3, "Interrupted atomic write retains last complete state");
            Files.write(file.toPath(), "{broken".getBytes(StandardCharsets.UTF_8));
            try { reopened.add("No overwrite", single); throw new AssertionError("Corruption silently overwritten"); }
            catch (org.json.JSONException expected) { }
            check(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).equals("{broken"), "Corrupt original retained for recovery");
        } finally { new android.util.AtomicFile(file).delete(); }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
