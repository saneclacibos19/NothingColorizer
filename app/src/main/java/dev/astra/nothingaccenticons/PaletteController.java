package dev.astra.nothingaccenticons;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** On-demand commands only. Never changes ColorBlendr's overlays or app state. */
final class PaletteController {
    static final String[] STYLES = {"TONAL_SPOT", "VIBRANT", "EXPRESSIVE", "SPRITZ", "RAINBOW",
            "FRUIT_SALAD", "MONOCHROMATIC"};
    private static final String SETTING = "theme_customization_overlay_packages";
    private static final String A = "com.android.shell:nothing_accent_icons_a";
    private static final String B = "com.android.shell:nothing_accent_icons_b";
    private final Context context;
    private final SharedPreferences journal;

    PaletteController(Context context) {
        this.context = context.getApplicationContext();
        journal = context.getSharedPreferences("palette_journal", Context.MODE_PRIVATE);
    }

    String check() throws Exception {
        if (context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            throw new IOException("Нужно однократно выполнить через ADB: pm grant dev.astra.nothingaccenticons android.permission.WRITE_SECURE_SETTINGS");
        }
        return "Доступ к системной палитре есть. Root для цвета и Monet style не нужен.";
    }

    String checkRoot() throws Exception {
        String uid = run("id -u");
        if (!uid.equals("0")) throw new IOException("Root не предоставлен");
        return "Root доступен";
    }

    void applySeed(String seed, String style) throws Exception {
        check();
        ColorSettings.parseColor(seed);
        if (!Set.of(STYLES).contains(style)) throw new IllegalArgumentException("Неизвестный Monet style");
        String before = readTheme();
        JSONObject theme = before.equals("null") ? new JSONObject() : new JSONObject(before);
        String hex = seed.substring(1).toLowerCase(java.util.Locale.ROOT);
        theme.put("android.theme.customization.system_palette", hex);
        theme.put("android.theme.customization.accent_color", hex);
        theme.put("android.theme.customization.theme_style", style);
        theme.put("android.theme.customization.color_source", "preset");
        theme.put("_applied_timestamp", System.currentTimeMillis());
        theme.put("_nothing_accent_managed", true);
        String after = theme.toString();
        // Journal before the privileged write so interrupted applications remain recoverable.
        if (!journal.contains("before")) {
            if (!journal.edit().putString("before", before).commit()) throw new IOException("Не сохранён откат");
        } else if (!before.equals(journal.getString("after", ""))
                && !before.equals(journal.getString("pending_before", ""))) {
            throw new IOException("Палитру изменило другое приложение. Сначала завершите предыдущий сеанс/откат.");
        }
        if (!journal.edit().putString("after", after).putString("pending_before", before).commit()) {
            throw new IOException("Не сохранён журнал");
        }
        writeTheme(after);
        if (!readTheme().equals(after)) throw new IOException("Система не подтвердила запись палитры");
        if (!journal.edit().remove("pending_before").commit()) throw new IOException("Не завершён журнал операции");
    }

    void restoreSeed() throws Exception {
        check();
        if (!journal.contains("before")) throw new IOException("Нет сохранённой исходной палитры");
        String current = readTheme();
        String before = journal.getString("before", "null");
        if (!current.equals(before) && !current.equals(journal.getString("after", ""))
                && !current.equals(journal.getString("pending_before", ""))) {
            throw new IOException("Палитра уже изменена извне: откат не будет перезаписывать чужие настройки");
        }
        writeTheme(before);
        if (!readTheme().equals(before)) throw new IOException("Откат не подтверждён");
        if (!journal.edit().clear().commit()) throw new IOException("Не очищен журнал отката");
    }

    void applyOverrides(String text) throws Exception {
        var overrides = PaletteCommands.parseOverrides(text);
        if (overrides.isEmpty()) { clearOverrides(); return; }
        String xml = PaletteCommands.overlayXml(overrides);
        // Stage in an inactive slot. A failed registration leaves the previous slot untouched.
        String active = run("cmd overlay list --user current android");
        String next = active.contains("[x] " + A) ? B : A;
        String old = next.equals(A) ? B : A;
        String name = next.substring(next.indexOf(':') + 1);
        String script = "set -e\nf=$(mktemp /data/local/tmp/nothing-accent.XXXXXX)\n"
                + "trap 'rm -f \"$f\"' EXIT\nprintf '%s' " + PaletteCommands.quote(xml)
                + " > \"$f\"\nchmod 644 \"$f\"\ncmd overlay fabricate --target android --name " + name
                + " --file \"$f\"\ncmd overlay enable --user current " + next
                + "\ncmd overlay set-priority --user current " + next + " highest\n";
        try { run(script); }
        catch (Exception error) {
            try { run("cmd overlay disable --user current " + next); }
            catch (Exception rollback) { error.addSuppressed(rollback); }
            throw error;
        }
        if (active.contains("[x] " + old)) run("cmd overlay disable --user current " + old);
    }

    void clearOverrides() throws Exception {
        String active = run("cmd overlay list --user current android");
        for (String name : new String[]{A, B}) {
            if (active.contains("[x] " + name)) run("cmd overlay disable --user current " + name);
        }
    }

    private String run(String command) throws Exception {
        File output = File.createTempFile("root-", ".txt", context.getCacheDir());
        Process process = null;
        try {
            process = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).redirectOutput(output).start();
            if (!process.waitFor(30, TimeUnit.SECONDS)) throw new IOException("Root-команда не ответила за 30 секунд");
            if (output.length() > 65536) throw new IOException("Слишком большой ответ root");
            String text = new String(Files.readAllBytes(output.toPath()), StandardCharsets.UTF_8).trim();
            if (process.exitValue() != 0) throw new IOException("Root: " + text);
            return text;
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
            Files.deleteIfExists(output.toPath());
        }
    }

    private String readTheme() {
        String value = android.provider.Settings.Secure.getString(context.getContentResolver(), SETTING);
        return value == null ? "null" : value;
    }

    private void writeTheme(String value) throws IOException {
        if (!android.provider.Settings.Secure.putString(context.getContentResolver(), SETTING,
                value.equals("null") ? null : value)) throw new IOException("Android отказал в записи палитры");
    }
}
