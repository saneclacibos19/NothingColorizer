package dev.astra.nothingaccenticons;

import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import io.github.libxposed.api.XposedModule;

/** Authenticated framework preferences, not a public receiver or an app service. */
final class ApplyCommands {
    static final String PREFS = "apply_commands";
    private final SharedPreferences preferences;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener;

    ApplyCommands(XposedModule module, String packageName) {
        int target = "com.nothing.launcher".equals(packageName) ? ApplyTargets.LAUNCHER : ApplyTargets.SYSTEM_UI;
        String key = ApplyTargets.commandKey(target, ApplyTargets.userIdForUid(android.os.Process.myUid()));
        preferences = module.getRemotePreferences(PREFS);
        ApplyToken token = new ApplyToken(preferences.getString(key, ""));
        Handler main = new Handler(Looper.getMainLooper());
        listener = (changed, name) -> {
            if (key.equals(name) && token.accept(changed.getString(key, ""))) {
                // The OS relaunches its home / persistent SystemUI service with the new snapshot.
                main.post(() -> android.os.Process.killProcess(android.os.Process.myPid()));
            }
        };
        preferences.registerOnSharedPreferenceChangeListener(listener);
    }
}
