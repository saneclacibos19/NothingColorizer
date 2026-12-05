package dev.astra.nothingaccenticons;

import android.app.Application;
import android.app.UiModeManager;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import java.util.HashSet;
import java.util.Set;

/** Short-lived owner-only capability experiment, absent from release APKs. */
public final class ThemeProbeModule extends IconTintModule {
    private SharedPreferences preferences;
    private SharedPreferences.OnSharedPreferenceChangeListener listener;
    private final Set<String> seen = new HashSet<>();
    private boolean registered;
    private PaletteProbe paletteProbe;

    @Override public void onPackageReady(PackageReadyParam param) {
        super.onPackageReady(param);
        if (!param.isFirstPackage() || !"com.android.systemui".equals(param.getPackageName())
                || android.os.Process.myUid() / 100000 != 0 || registered) return;
        try {
            var current = (Application) Class.forName("android.app.ActivityThread")
                    .getDeclaredMethod("currentApplication").invoke(null);
            if (current != null && "com.android.systemui".equals(current.getPackageName())) {
                connect(current);
                return;
            }
            hook(param.getClassLoader().loadClass("com.android.systemui.SystemUIApplication").getDeclaredMethod("onCreate"))
                    .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                        Object result = chain.proceed();
                        connect((Application) chain.getThisObject());
                        return result;
                    });
            registered = true;
        } catch (ReflectiveOperationException error) {
            log(Log.ERROR, "NothingAccentIcons", "Theme probe unavailable", error);
        }
    }

    private void connect(Application application) {
        var manager = application.getSystemService(UiModeManager.class);
        preferences = getRemotePreferences("theme_probe");
        seen.add(preferences.getString("request", "")); // Never replay startup state.
        Handler main = new Handler(Looper.getMainLooper());
        listener = (changed, key) -> {
            if (!"request".equals(key)) return;
            String request = changed.getString(key, "");
            main.post(() -> {
                if (seen.size() >= 5 || !seen.add(request)) return;
                if (!ThemeProbeCommand.accept(request, SystemClock.elapsedRealtime(), manager.getNightMode(), 0)) return;
                try {
                    manager.setNightMode(Integer.parseInt(request.split(":")[2]));
                    log(Log.INFO, "NothingAccentIcons", "Theme probe SYSTEM mode=" + manager.getNightMode());
                } catch (RuntimeException error) {
                    log(Log.ERROR, "NothingAccentIcons", "Theme probe denied", error);
                }
            });
        };
        preferences.registerOnSharedPreferenceChangeListener(listener);
        registered = true;
        try { paletteProbe = new PaletteProbe(this, application); }
        catch (ReflectiveOperationException | RuntimeException error) {
            log(Log.ERROR, "NothingAccentIcons", "Palette probe unavailable", error);
        }
        log(Log.INFO, "NothingAccentIcons", "Debug theme probe ready (owner SystemUI only)");
    }
}
