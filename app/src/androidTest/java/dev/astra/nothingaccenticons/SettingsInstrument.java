package dev.astra.nothingaccenticons;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;

/** Explicit, temporary device roundtrip. No test entry point is packaged in the app. */
public final class SettingsInstrument extends Instrumentation {
    private Bundle options;
    @Override public void onCreate(Bundle arguments) { options = arguments; start(); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            Context context = getTargetContext();
            PaletteController palette = new PaletteController(context);
            result.putString("access", palette.check());
            if ("ui_navigation".equals(options.getString("mode"))) {
                SettingsNavigationDeviceTest.run(this);
                result.putString("ui_navigation", "Elements sections, settings gear and text-only lockscreen controls passed");
            }
            if ("lockscreen".equals(options.getString("mode"))) {
                java.util.concurrent.atomic.AtomicReference<Throwable> failed = new java.util.concurrent.atomic.AtomicReference<>();
                runOnMainSync(() -> {
                    try { LockscreenDateDeviceTest.run(context); LockscreenDrawDeviceTest.run(); LockscreenChargingDeviceTest.run(context); }
                    catch (Throwable error) { failed.set(error); }
                });
                if (failed.get() != null) throw new AssertionError("Lockscreen rendering", failed.get());
                result.putString("lockscreen", "Date URI isolation/alpha/position, glyph RGB/alpha pixels, native Paint and exception Canvas restore passed; not live lockscreen acceptance");
            }
            if ("fingerprint_prompts".equals(options.getString("mode"))) {
                int id = context.getResources().getIdentifier("fingerprint_error_not_match", "string", "android");
                if (id == 0 || !FingerprintPromptTint.matches(context, context.getText(id))
                        || !FingerprintPromptTint.matches(context, "Удерживайте дольше\nУдерживайте палец на сканере, пока не почувствуете вибрацию.")
                        || FingerprintPromptTint.matches(context, "Введите PIN-код")
                        || FingerprintPromptTint.matches(context, null)) {
                    throw new AssertionError("Fingerprint prompts must match only the expected messages");
                }
                result.putString("fingerprint_prompts", "Real framework rejection text and recorded Nothing help text matched; PIN prompt unaffected");
                Context systemUi = context.createPackageContext("com.android.systemui", 0);
                int swipe = systemUi.getResources().getIdentifier("keyguard_unlock", "string", "com.android.systemui");
                if (swipe == 0 || !FingerprintPromptTint.matchesUnlock(systemUi, systemUi.getText(swipe))
                        || FingerprintPromptTint.matchesUnlock(systemUi, "Удерживайте дольше")) {
                    throw new AssertionError("Unlock hint must match separately from fingerprint prompts");
                }
                result.putString("unlock_prompt", "SystemUI swipe-to-unlock resource matched separately from fingerprint prompts");
            }
            if ("theme_access".equals(options.getString("mode"))) checkThemeAccess(context, result);
            if ("color_editor".equals(options.getString("mode"))) {
                ColorEditorDeviceTest.run(this);
                result.putString("color_editor", "HSV controls/HEX validation/cancel/draft-only accept and Activity recreation passed; no system apply invoked");
            }
            if ("collection_ui".equals(options.getString("mode"))) {
                var failure = new java.util.concurrent.atomic.AtomicReference<Throwable>();
                runOnMainSync(() -> {
                    try { PaletteCollectionDeviceTest.run(context); }
                    catch (Throwable error) { failure.set(error); }
                });
                if (failure.get() != null) throw new AssertionError("Collection UI", failure.get());
                result.putString("collection_ui", "Collection view grid and sample rendering passed");
            }
            if ("palette_generator".equals(options.getString("mode"))) {
                result.putString("palette_generator", PaletteGeneratorDeviceTest.run(context));
            }
            if ("preview_showcase".equals(options.getString("mode"))) {
                var failure = new java.util.concurrent.atomic.AtomicReference<Throwable>();
                var value = new java.util.concurrent.atomic.AtomicReference<String>();
                runOnMainSync(() -> {
                    try { value.set(PreviewShowcaseDeviceTest.run(context)); }
                    catch (Throwable error) { failure.set(error); }
                });
                if (failure.get() != null) throw new AssertionError("Preview showcase", failure.get());
                result.putString("preview_showcase", value.get());
            }
            if ("palette_document".equals(options.getString("mode"))) {
                PaletteDocumentDeviceTest.run();
                PaletteLibraryDeviceTest.run(context);
                result.putString("palette_document", "Legacy/v2 roundtrip and atomic collection CRUD/failure recovery passed");
            }
            if ("logo".equals(options.getString("mode"))) {
                LogoDeviceTest.run(context);
                result.putString("logo", "Installed adaptive icon, foreground pixels, monochrome geometry/tint and native mask passed; not Launcher visual acceptance");
            }
            if ("theme_bridge".equals(options.getString("mode"))) checkThemeBridge(context, result);
            if ("reload_systemui".equals(options.getString("mode"))) reloadSystemUi(context, result);
            if ("palette_request".equals(options.getString("mode"))) publishPaletteProbe(context, result);
            if ("palette_refresh".equals(options.getString("mode"))) refreshManagedPalette(context, result);
            if ("remote".equals(options.getString("mode"))) {
                SettingsApp app = (SettingsApp) context.getApplicationContext();
                for (int attempt = 0; attempt < 30 && !app.connected(); attempt++) SystemClock.sleep(100);
                result.putString("remote", app.remote().getAll().toString());
            }
            if ("sequence".equals(options.getString("mode"))) checkSequence(context, palette, result);
            if ("widget_scope".equals(options.getString("mode"))) {
                java.util.concurrent.atomic.AtomicReference<Throwable> failed = new java.util.concurrent.atomic.AtomicReference<>();
                runOnMainSync(() -> {
                    try { checkWidgetScope(context); }
                    catch (Throwable error) { failed.set(error); }
                });
                if (failed.get() != null) throw new AssertionError("Widget scope", failed.get());
                result.putString("widget_scope", "Provider classification, cache invalidation and foreign-provider exclusion passed");
            }
            if ("apply_launcher".equals(options.getString("mode"))) checkAutomaticApply(context, result);
            if ("apply_calendar".equals(options.getString("mode"))) checkAutomaticApply(context, result);
            if ("apply_points".equals(options.getString("mode"))) checkAutomaticApply(context, result);
            if ("points".equals(options.getString("mode"))) {
                PointsPaintsDeviceTest.run();
                result.putString("points", "1000 draws, actual pixels, cached paints, warning red, exception restore and zero usage passed");
            }
            if ("roundtrip".equals(options.getString("mode"))) {
                if (context.getSharedPreferences("palette_journal", Context.MODE_PRIVATE).contains("before")) {
                    throw new IllegalStateException("Existing palette session: refusing to replace its rollback");
                }
                int before = context.getColor(android.R.color.system_accent1_100);
                try {
                    palette.applySeed("#0077ff", "VIBRANT");
                    Bundle written = new Bundle();
                    written.putString("written", android.provider.Settings.Secure.getString(context.getContentResolver(),
                            "theme_customization_overlay_packages"));
                    written.putInt("uid", android.os.Process.myUid());
                    sendStatus(1, written);
                    int after = before;
                    for (int attempt = 0; attempt < 50 && after == before; attempt++) {
                        SystemClock.sleep(100);
                        after = context.getColor(android.R.color.system_accent1_100);
                    }
                    if (after == before) throw new AssertionError("Native palette resources did not change: " + Integer.toHexString(before));
                    result.putString("colors", Integer.toHexString(before) + " -> " + Integer.toHexString(after));
                } finally { palette.restoreSeed(); }
                result.putString("roundtrip", "System resources changed; original secure setting restored");
            }
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("failure", android.util.Log.getStackTraceString(error));
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void refreshManagedPalette(Context context, Bundle result) throws Exception {
        if (android.os.Process.myUid() / 100000 != 0 || !shell("am get-current-user").equals("0")) {
            throw new IllegalStateException("Owner must remain active");
        }
        String key = "theme_customization_overlay_packages";
        var resolver = context.getContentResolver();
        String before = android.provider.Settings.Secure.getString(resolver, key);
        var json = new org.json.JSONObject(before);
        if (!json.optBoolean("_nothing_accent_managed", false) || json.has("_nothing_probe_nonce")) {
            throw new IllegalStateException("Existing managed theme without another probe required");
        }
        String temporary = json.put("_nothing_probe_nonce", java.util.UUID.randomUUID().toString()).toString();
        try {
            if (!before.equals(android.provider.Settings.Secure.getString(resolver, key))) {
                throw new IllegalStateException("Concurrent theme edit");
            }
            if (!android.provider.Settings.Secure.putString(resolver, key, temporary)) throw new IllegalStateException("Refresh signal failed");
            SystemClock.sleep(1000);
        } finally {
            String current = android.provider.Settings.Secure.getString(resolver, key);
            if (temporary.equals(current)) {
                if (!android.provider.Settings.Secure.putString(resolver, key, before)) throw new IllegalStateException("JSON restore failed");
            } else if (!before.equals(current)) throw new IllegalStateException("External theme edit; refusing overwrite");
            if (!before.equals(android.provider.Settings.Secure.getString(resolver, key))) throw new AssertionError("Theme JSON not restored");
        }
        result.putString("palette_refresh", "Observer signalled; exact JSON restored; resource convergence must be checked separately");
    }

    private void publishPaletteProbe(Context context, Bundle result) throws Exception {
        if (android.os.Process.myUid() / 100000 != 0 || !shell("am get-current-user").equals("0")) {
            throw new IllegalStateException("Owner must remain active");
        }
        var app = (SettingsApp) context.getApplicationContext();
        for (int i = 0; i < 30 && !app.connected(); i++) SystemClock.sleep(100);
        var method = SettingsApp.class.getDeclaredMethod("preferences", String.class);
        method.setAccessible(true);
        var preferences = (android.content.SharedPreferences) method.invoke(app, "palette_probe");
        if (!preferences.getString("request", "").equals(options.getString("expected", ""))) {
            throw new IllegalStateException("Unexpected diagnostic request; refusing overwrite");
        }
        int accent = Integer.parseInt(options.getString("accent", "0"));
        if (accent < -1 || accent > 3) throw new IllegalArgumentException("Invalid accent");
        if (accent == -1) {
            if (!preferences.edit().remove("request").commit()) throw new IllegalStateException("Cleanup failed");
            result.putString("palette_request_token", "");
            return;
        }
        String payload = "off";
        if (accent != 0) {
            var json = new org.json.JSONObject(android.provider.Settings.Secure.getString(context.getContentResolver(),
                    "theme_customization_overlay_packages"));
            if (!"TONAL_SPOT".equals(json.optString("android.theme.customization.theme_style"))) {
                throw new IllegalStateException("TONAL_SPOT required");
            }
            String seed = json.getString("android.theme.customization.system_palette").replace("#", "");
            if (!seed.matches("[0-9a-fA-F]{6}")) throw new IllegalStateException("Explicit seed required");
            String[] seeds = {seed, seed, seed};
            seeds[accent - 1] = "0077ff";
            payload = String.join(":", seeds);
        }
        String request = java.util.UUID.randomUUID() + ":" + (SystemClock.elapsedRealtime() + 5000) + ":" + payload;
        if (!preferences.edit().putString("request", request).commit()) throw new IllegalStateException("Publish failed");
        result.putString("palette_request_token", request);
        result.putString("palette_request", "Published only; actual resources must be checked separately");
    }

    private void reloadSystemUi(Context context, Bundle result) throws Exception {
        if (android.os.Process.myUid() / 100000 != 0) throw new IllegalStateException("Owner-only probe");
        var app = (SettingsApp) context.getApplicationContext();
        for (int i = 0; i < 30 && !app.connected(); i++) SystemClock.sleep(100);
        String before = ownerSystemUiPid();
        if (before.isBlank()) throw new IllegalStateException("SystemUI not running");
        if (!app.commands().edit().putString("systemui_0", java.util.UUID.randomUUID().toString()).commit()) {
            throw new IllegalStateException("Restart command publish failed");
        }
        for (int i = 0; i < 50; i++) {
            SystemClock.sleep(200);
            String after = ownerSystemUiPid();
            if (!after.isBlank() && !after.equals(before)) {
                result.putString("reload_systemui", before + " -> " + after);
                return;
            }
        }
        throw new AssertionError("SystemUI did not acknowledge existing restart command");
    }

    private String ownerSystemUiPid() throws Exception {
        for (String line : shell("ps -A -o UID,PID,NAME").split("\n")) {
            String[] fields = line.trim().split("\\s+");
            if (fields.length == 3 && fields[2].equals("com.android.systemui")
                    && fields[0].matches("[0-9]+") && Integer.parseInt(fields[0]) < 100000) return fields[1];
        }
        return "";
    }

    private void checkThemeBridge(Context context, Bundle result) throws Exception {
        if (android.os.Process.myUid() / 100000 != 0) throw new IllegalStateException("Owner-only probe");
        var app = (SettingsApp) context.getApplicationContext();
        for (int i = 0; i < 30 && !app.connected(); i++) SystemClock.sleep(100);
        var method = SettingsApp.class.getDeclaredMethod("preferences", String.class);
        method.setAccessible(true);
        var preferences = (android.content.SharedPreferences) method.invoke(app, "theme_probe");
        String saved = preferences.getString("request", null);
        if (saved != null) throw new IllegalStateException("Existing diagnostic request; refusing overwrite");
        var manager = context.getSystemService(android.app.UiModeManager.class);
        int before = manager.getNightMode();
        if (before != 1 && before != 2) throw new IllegalStateException("Fixed mode required");
        int target = before == 2 ? 1 : 2;
        String[] own = {null};
        try {
            sendThemeProbe(preferences, before, target, own);
            waitForNightMode(manager, target);
            result.putString("theme_bridge_observed", shell("cmd uimode night"));
            result.putInt("theme_bridge_mode", manager.getNightMode());
        } finally {
            int current = manager.getNightMode();
            if (current == target) {
                if (!java.util.Objects.equals(preferences.getString("request", null), own[0])) {
                    throw new IllegalStateException("External probe request; refusing overwrite");
                }
                sendThemeProbe(preferences, target, before, own);
                waitForNightMode(manager, before);
            } else if (current != before) throw new IllegalStateException("External mode change; refusing overwrite");
            if (java.util.Objects.equals(preferences.getString("request", null), own[0])) {
                var edit = preferences.edit();
                if (saved == null) edit.remove("request"); else edit.putString("request", saved);
                if (!edit.commit()) throw new IllegalStateException("Probe cleanup failed");
            } else throw new IllegalStateException("External probe request; refusing cleanup");
            result.putInt("theme_bridge_restored", manager.getNightMode());
        }
    }

    private void sendThemeProbe(android.content.SharedPreferences preferences, int before, int target, String[] own) {
        own[0] = java.util.UUID.randomUUID() + ":" + before + ":" + target + ":" + (SystemClock.elapsedRealtime() + 5000);
        if (!preferences.edit().putString("request", own[0]).commit()) throw new IllegalStateException("Probe publish failed");
    }

    private void waitForNightMode(android.app.UiModeManager manager, int expected) {
        for (int i = 0; i < 40 && manager.getNightMode() != expected; i++) SystemClock.sleep(100);
        if (manager.getNightMode() != expected) throw new AssertionError("SystemUI probe did not reach mode " + expected);
    }

    private void checkThemeAccess(Context context, Bundle result) {
        var manager = context.getSystemService(android.app.UiModeManager.class);
        int before = manager.getNightMode();
        if (before != android.app.UiModeManager.MODE_NIGHT_YES && before != android.app.UiModeManager.MODE_NIGHT_NO) {
            throw new IllegalStateException("Theme probe requires a fixed initial mode; not changing automatic/custom schedules");
        }
        int target = before == android.app.UiModeManager.MODE_NIGHT_YES
                ? android.app.UiModeManager.MODE_NIGHT_NO : android.app.UiModeManager.MODE_NIGHT_YES;
        result.putInt("theme_uid", android.os.Process.myUid());
        result.putBoolean("theme_permission", context.checkSelfPermission("android.permission.MODIFY_DAY_NIGHT_MODE")
                == android.content.pm.PackageManager.PERMISSION_GRANTED);
        try {
            try {
                manager.setNightMode(target);
                for (int i = 0; i < 10 && manager.getNightMode() == before; i++) SystemClock.sleep(100);
                result.putString("theme_access", manager.getNightMode() == target
                        ? "Application UID changed the configured SYSTEM mode" : "Application API returned without changing SYSTEM mode");
            } catch (SecurityException denied) {
                result.putString("theme_access", "Application UID denied: " + denied.getMessage());
            }
        } finally {
            int current = manager.getNightMode();
            if (current == target) manager.setNightMode(before);
            else if (current != before) throw new IllegalStateException("External theme mode change; refusing overwrite");
            if (manager.getNightMode() != before) throw new AssertionError("Initial SYSTEM night mode not restored");
            result.putInt("theme_restored_mode", before);
        }
    }

    private void checkAutomaticApply(Context context, Bundle result) throws Exception {
        SettingsApp app = (SettingsApp) context.getApplicationContext();
        for (int attempt = 0; attempt < 30 && !app.connected(); attempt++) SystemClock.sleep(100);
        java.util.Map<String, String> original = new java.util.HashMap<>();
        app.remote().getAll().forEach((key, value) -> { if (value instanceof String text) original.put(key, text); });
        java.util.Map<String, String> temporary = new java.util.HashMap<>(original);
        boolean points = "apply_points".equals(options.getString("mode"));
        boolean calendar = "apply_calendar".equals(options.getString("mode"));
        if (calendar) {
            temporary.put("widget_calendar", "stock".equals(options.getString("variant")) ? "stock" : "#0077ff");
        } else if (points) {
            temporary.put(PointsColors.BRIGHTNESS, options.getString("brightness", "120"));
            temporary.put(PointsColors.VISIBILITY, options.getString("visibility", "60"));
            if ("stock".equals(options.getString("variant"))) temporary.put("widget_screentime", "stock");
        } else temporary.put("widget_weather", "#ff6f61".equals(original.get("widget_weather")) ? "#61cfff" : "#ff6f61");
        MainActivity activity = (MainActivity) startActivitySync(new android.content.Intent(context, MainActivity.class)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        var publish = MainActivity.class.getDeclaredMethod("publishRemote", java.util.Map.class);
        publish.setAccessible(true);
        String before = shell("pidof com.nothing.launcher");
        String systemUiBefore = shell("pidof com.android.systemui");
        try {
            int targets = (int) publish.invoke(activity, temporary);
            if (targets != ApplyTargets.LAUNCHER) throw new AssertionError("Widget-only change must target only launcher");
            shell("input keyevent KEYCODE_HOME");
            String after = waitForNewLauncher(before);
            if (calendar || points) waitForWidget(calendar ? "dateView" : "ppv");
            else SystemClock.sleep(1000);
            if (!shell("pidof com.nothing.launcher").equals(after)) throw new AssertionError("Unexpected repeated launcher restart");
            if (!shell("pidof com.android.systemui").equals(systemUiBefore)) throw new AssertionError("Widget apply restarted SystemUI");
            if ((int) publish.invoke(activity, temporary) != 0) throw new AssertionError("Unchanged save must be a no-op");
            SystemClock.sleep(400);
            if (!shell("pidof com.nothing.launcher").equals(after)) throw new AssertionError("No-op save restarted launcher");
            android.graphics.Bitmap screenshot = getUiAutomation().takeScreenshot();
            if (screenshot != null) {
                try (var output = new java.io.FileOutputStream(new java.io.File(context.getCacheDir(), "widget-apply-test.png"))) {
                    screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output);
                } finally { screenshot.recycle(); }
            }
            result.putString(calendar ? "apply_calendar" : points ? "apply_points" : "apply_launcher", "Real save path restarted launcher once: " + before + " -> " + after
                    + "; no-op save and SystemUI isolation passed");
        } finally {
            if (!app.remote().getAll().equals(temporary) && !app.remote().getAll().equals(original)) {
                throw new IllegalStateException("External settings change; test will not overwrite it");
            }
            String beforeRestore = shell("pidof com.nothing.launcher");
            int targets = (int) publish.invoke(activity, original);
            if (targets == ApplyTargets.LAUNCHER) {
                shell("input keyevent KEYCODE_HOME");
                waitForNewLauncher(beforeRestore);
            }
            if (!app.remote().getAll().equals(original)) throw new AssertionError("Original widget settings not restored");
            runOnMainSync(activity::finish);
        }
    }

    private void waitForWidget(String id) throws Exception {
        var automation = getUiAutomation();
        var info = automation.getServiceInfo();
        info.flags |= android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                | android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
        automation.setServiceInfo(info);
        String lastPackage = "no active window";
        for (int attempt = 0; attempt < 100; attempt++) {
            if (attempt == 10) shell("input keyevent KEYCODE_HOME");
            var root = automation.getRootInActiveWindow();
            if (root != null) lastPackage = String.valueOf(root.getPackageName());
            if (root != null && "com.nothing.launcher".equals(String.valueOf(root.getPackageName()))) {
                // Plugin resource IDs appear in the tree but cannot be resolved by Launcher ID lookup.
                var pending = new java.util.ArrayDeque<android.view.accessibility.AccessibilityNodeInfo>();
                pending.add(root);
                while (!pending.isEmpty()) {
                    var node = pending.remove();
                    if (("com.nothing.hearthstone:id/" + id).equals(node.getViewIdResourceName())
                            && node.isVisibleToUser()) {
                        SystemClock.sleep(300); // Let the visible widget submit its first frame.
                        return;
                    }
                    for (int i = 0; i < node.getChildCount(); i++) {
                        var child = node.getChild(i);
                        if (child != null) pending.add(child);
                    }
                }
            }
            SystemClock.sleep(200);
        }
        var screenshot = automation.takeScreenshot();
        if (screenshot != null) {
            try (var output = new java.io.FileOutputStream(new java.io.File(getTargetContext().getCacheDir(), "widget-readiness-failure.png"))) {
                screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output);
            } finally { screenshot.recycle(); }
        }
        var ids = new java.util.TreeSet<String>();
        var pending = new java.util.ArrayDeque<android.view.accessibility.AccessibilityNodeInfo>();
        var root = automation.getRootInActiveWindow();
        if (root != null) pending.add(root);
        while (!pending.isEmpty()) {
            var node = pending.remove();
            if (node.getViewIdResourceName() != null) ids.add(node.getViewIdResourceName());
            for (int i = 0; i < node.getChildCount(); i++) {
                var child = node.getChild(i);
                if (child != null) pending.add(child);
            }
        }
        throw new AssertionError("Widget not visible after apply: " + id + "; active package=" + lastPackage + "; ids=" + ids);
    }

    private String waitForNewLauncher(String before) throws Exception {
        for (int attempt = 0; attempt < 30; attempt++) {
            SystemClock.sleep(200);
            String after = shell("pidof com.nothing.launcher");
            if (!after.isBlank() && !after.equals(before)) return after;
        }
        throw new AssertionError("Launcher did not apply settings automatically");
    }

    private String shell(String command) throws Exception {
        try (var input = new android.os.ParcelFileDescriptor.AutoCloseInputStream(getUiAutomation().executeShellCommand(command));
                var output = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096]; int count;
            while ((count = input.read(buffer)) != -1) {
                if (output.size() + count > 65536) throw new IllegalStateException("Unexpected output size");
                output.write(buffer, 0, count);
            }
            return output.toString(java.nio.charset.StandardCharsets.UTF_8.name()).trim();
        }
    }

    private void checkWidgetScope(Context context) throws Exception {
        WidgetScope scope = new WidgetScope(getClass().getClassLoader());
        var clock = new com.nothing.cardhost.CardWidgetHostView(context, new android.content.ComponentName(
                "com.nothing.hearthstone", "com.nothing.hearthstone.clock.provider.DigitalWidgetProvider"));
        var photo = new com.nothing.cardhost.CardWidgetHostView(context, new android.content.ComponentName(
                "com.nothing.hearthstone", "com.nothing.hearthstone.photo.provider.PhotoWidgetCircleProvider"));
        var foreign = new com.nothing.cardhost.CardWidgetHostView(context, new android.content.ComponentName(
                "another.app", "another.app.Provider"));
        android.widget.TextView text = new android.widget.TextView(context);
        clock.addView(text);
        if (scope.kind(text) != WidgetKinds.Kind.CLOCKS) throw new AssertionError("Identify actual clock owner, not TextView class");
        clock.removeView(text); photo.addView(text); scope.attached(text);
        if (scope.kind(text) != WidgetKinds.Kind.PHOTO) throw new AssertionError("Reattachment must invalidate old clock ownership");
        photo.removeView(text); foreign.addView(text); scope.attached(text);
        if (scope.kind(text) != null) throw new AssertionError("An unrelated provider must not inherit Nothing coloring");
    }

    private void checkSequence(Context context, PaletteController palette, Bundle result) throws Exception {
        String key = "theme_customization_overlay_packages";
        String before = android.provider.Settings.Secure.getString(context.getContentResolver(), key);
        var journal = context.getSharedPreferences("palette_journal", Context.MODE_PRIVATE);
        var savedJournal = new java.util.HashMap<>(journal.getAll());
        String expected = before;
        try {
            int oldColor = context.getColor(android.R.color.system_accent1_100);
            palette.applySeed("#0077ff", "VIBRANT");
            expected = android.provider.Settings.Secure.getString(context.getContentResolver(), key);
            String target = "";
            boolean matched = false;
            String lastDump = "";
            for (int attempt = 0; attempt < 30; attempt++) {
                SystemClock.sleep(200);
                int color = context.getColor(android.R.color.system_accent1_100);
                if (color == oldColor) continue;
                target = "mLightModeIconColorSingleTone: 0x" + Integer.toHexString(color);
                try (var fd = getUiAutomation().executeShellCommand(
                        "dumpsys activity service com.android.systemui/.SystemUIService DarkIconDispatcherImpl");
                        var input = new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd);
                        var output = new java.io.ByteArrayOutputStream()) {
                    byte[] buffer = new byte[4096]; int count;
                    while ((count = input.read(buffer)) != -1) {
                        if (output.size() + count > 65536) throw new IllegalStateException("Unexpected dump size");
                        output.write(buffer, 0, count);
                    }
                    lastDump = output.toString(java.nio.charset.StandardCharsets.UTF_8.name());
                }
                if (lastDump.contains(target)) { matched = true; break; }
            }
            if (!matched) throw new AssertionError("Dispatcher did not follow changed native resource: " + target + "\n" + lastDump);
            result.putString("sequence", "Changed Android color and live dispatcher agree: " + target);
        } finally {
            String current = android.provider.Settings.Secure.getString(context.getContentResolver(), key);
            if (!java.util.Objects.equals(current, expected)) {
                throw new IllegalStateException("External theme change detected; test will not overwrite it");
            }
            if (!android.provider.Settings.Secure.putString(context.getContentResolver(), key, before)) {
                throw new IllegalStateException("Could not restore theme after temporary test");
            }
            var edit = journal.edit().clear();
            savedJournal.forEach((name, value) -> { if (value instanceof String text) edit.putString(name, text); });
            if (!edit.commit()) throw new IllegalStateException("Could not restore palette journal");
        }
    }
}
