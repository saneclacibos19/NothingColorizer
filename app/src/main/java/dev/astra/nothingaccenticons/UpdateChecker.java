package dev.astra.nothingaccenticons;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;
import org.json.JSONObject;

/** One-shot update check against GitHub Releases; silent via root, package installer otherwise. */
final class UpdateChecker {
    private static final String RELEASE = "https://api.github.com/repos/saneclacibos19/NothingColorizer/releases/latest";
    private static final int API_LIMIT = 512 * 1024, APK_LIMIT = 64 * 1024 * 1024;
    private static final AtomicBoolean autoChecked = new AtomicBoolean(), running = new AtomicBoolean();

    private UpdateChecker() { }

    static void autoCheck(MainActivity activity) {
        if (autoChecked.compareAndSet(false, true)) check(activity, false);
    }

    static void check(MainActivity activity, boolean manual) {
        if (!running.compareAndSet(false, true)) return;
        Context context = activity.getApplicationContext();
        new Thread(() -> {
            boolean reportErrors = manual;
            try {
                PackageManager pm = context.getPackageManager();
                PackageInfo current = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                ByteArrayOutputStream json = new ByteArrayOutputStream();
                fetch(RELEASE, API_LIMIT, json);
                JSONObject release = new JSONObject(json.toString(StandardCharsets.UTF_8));
                String tag = release.optString("tag_name").trim();
                if (UpdateVersion.compare(tag, current.versionName) <= 0) {
                    if (manual) status(activity, activity.getString(R.string.update_none));
                    return;
                }
                String url = apkUrl(release, tag);
                if (url == null) throw new IOException(activity.getString(R.string.update_no_apk));
                reportErrors = true;
                status(activity, activity.getString(R.string.update_downloading, tag));
                File dir = new File(context.getCacheDir(), "updates");
                if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("No cache directory");
                File apk = new File(dir, "update.apk");
                File pending = new File(dir, "pending.apk");
                try {
                    try (FileOutputStream out = new FileOutputStream(pending)) { fetch(url, APK_LIMIT, out); }
                    PackageInfo next = pm.getPackageArchiveInfo(pending.getPath(), PackageManager.GET_SIGNING_CERTIFICATES);
                    if (next == null || !current.packageName.equals(next.packageName)
                            || next.signingInfo == null || current.signingInfo == null
                            || !Arrays.equals(current.signingInfo.getApkContentsSigners(), next.signingInfo.getApkContentsSigners())
                            || next.getLongVersionCode() <= current.getLongVersionCode()
                            || !UpdateVersion.matches(tag, next.versionName)) {
                        throw new IOException("Invalid update APK");
                    }
                    Files.move(pending.toPath(), apk.toPath(), StandardCopyOption.ATOMIC_MOVE);
                } finally { Files.deleteIfExists(pending.toPath()); }
                if (!rootAvailable()) {
                    installWithSystem(activity);
                    return;
                }
                status(activity, activity.getString(R.string.update_installing, tag));
                String error = rootInstall(context, apk);
                if (error == null) status(activity, activity.getString(R.string.update_installed, tag));
                else status(activity, activity.getString(R.string.update_install_failed, error));
            } catch (Exception error) {
                if (reportErrors) status(activity, activity.getString(R.string.update_failed, String.valueOf(error.getMessage())));
            } finally { running.set(false); }
        }, "github-update").start();
    }

    private static String apkUrl(JSONObject release, String tag) {
        String expected = "NothingColorizer-" + tag.replaceFirst("^v", "") + ".apk";
        JSONArray assets = release.optJSONArray("assets");
        if (assets == null) return null;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) continue;
            String name = asset.optString("name");
            String url = asset.optString("browser_download_url");
            if (expected.equals(name)
                    && url.startsWith("https://")) return url;
        }
        return null;
    }

    private static void fetch(String address, int limit, OutputStream out) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(30000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "NothingColorizer");
        try {
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
            try (InputStream in = connection.getInputStream()) {
                byte[] buffer = new byte[16384];
                int read, total = 0;
                while ((read = in.read(buffer)) != -1) {
                    total += read;
                    if (total > limit) throw new IOException("Response too large");
                    out.write(buffer, 0, read);
                }
            }
        } finally { connection.disconnect(); }
    }

    private static boolean rootAvailable() {
        try {
            Process process = new ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start();
            if (!process.waitFor(5, TimeUnit.SECONDS)) { process.destroyForcibly(); return false; }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return process.exitValue() == 0 && output.contains("uid=0");
        } catch (Exception error) { return false; }
    }

    /** Returns null on success, or the failure text when root was available but install failed. */
    private static String rootInstall(Context context, File apk) throws Exception {
        File output = File.createTempFile("update-", ".txt", context.getCacheDir());
        try {
            Process process = new ProcessBuilder("su", "-c", "pm install -r -S " + apk.length() + " -")
                    .redirectInput(apk).redirectErrorStream(true).redirectOutput(output).start();
            if (!process.waitFor(120, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return context.getString(R.string.update_timeout);
            }
            String text = new String(Files.readAllBytes(output.toPath()), StandardCharsets.UTF_8).trim();
            if (process.exitValue() == 0 && text.contains("Success")) return null;
            return text.isEmpty() ? "pm install exited " + process.exitValue() : text;
        } finally { Files.deleteIfExists(output.toPath()); }
    }

    private static void installWithSystem(MainActivity activity) {
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (!activity.getPackageManager().canRequestPackageInstalls()) {
                activity.message(activity.getString(R.string.update_permission));
                try {
                    activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + activity.getPackageName())));
                } catch (Exception error) {
                    activity.message(activity.getString(R.string.update_failed, String.valueOf(error.getMessage())));
                }
                return;
            }
            Uri uri = new Uri.Builder().scheme("content").authority(activity.getPackageName() + ".updates")
                    .appendPath("update.apk").build();
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception error) {
                activity.message(activity.getString(R.string.update_failed, String.valueOf(error.getMessage())));
            }
        });
    }

    private static void status(MainActivity activity, String text) {
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            activity.message(text);
        });
    }
}
