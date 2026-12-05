package dev.astra.nothingaccenticons;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Bounded TONAL_SPOT experiment. Existing shared overlays intentionally affect owner and profiles. */
final class PaletteProbe {
    private final XposedModule module;
    private final Application application;
    private final SharedPreferences preferences;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> seen = new HashSet<>();
    private final ThreadLocal<int[]> constructing = new ThreadLocal<>();
    private final ThreadLocal<Boolean> generating = new ThreadLocal<>();
    private final Class<?> controllerType;
    private final Method evaluate, material;
    private final Constructor<?> scheme;
    private final Field style;
    private final Field userTracker;
    private final Method currentUser;
    private volatile int[] active;
    private String session;
    private volatile String sessionJson;
    private SharedPreferences.OnSharedPreferenceChangeListener listener;

    PaletteProbe(XposedModule module, Application application) throws ReflectiveOperationException {
        this.module = module;
        this.application = application;
        ClassLoader loader = application.getClassLoader();
        controllerType = loader.loadClass("com.android.systemui.theme.ThemeOverlayController");
        evaluate = controllerType.getDeclaredMethod("reevaluateSystemTheme", boolean.class);
        evaluate.setAccessible(true);
        style = controllerType.getDeclaredField("mThemeStyle");
        style.setAccessible(true);
        userTracker = controllerType.getDeclaredField("mUserTracker");
        userTracker.setAccessible(true);
        currentUser = loader.loadClass("com.android.systemui.settings.UserTracker").getMethod("getUserId");
        Class<?> colorScheme = loader.loadClass("com.android.systemui.monet.ColorScheme");
        scheme = colorScheme.getConstructor(int.class, boolean.class, int.class, double.class);
        material = colorScheme.getMethod("getMaterialScheme");
        Class<?> dynamic = loader.loadClass("com.google.ux.material.libmonet.dynamiccolor.DynamicScheme");
        Class<?> tonal = loader.loadClass("com.google.ux.material.libmonet.palettes.TonalPalette");
        var constructor = dynamic.getConstructor(loader.loadClass("com.google.ux.material.libmonet.hct.Hct"),
                loader.loadClass("com.google.ux.material.libmonet.dynamiccolor.Variant"), boolean.class, double.class,
                tonal, tonal, tonal, tonal, tonal, Optional.class);
        Field[] palettes = {dynamic.getField("primaryPalette"), dynamic.getField("secondaryPalette"), dynamic.getField("tertiaryPalette")};
        module.hook(constructor).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
            int[] seeds = constructing.get();
            if (seeds == null || Boolean.TRUE.equals(generating.get())) return chain.proceed();
            Object[] args = new Object[10];
            for (int i = 0; i < args.length; i++) args[i] = chain.getArg(i);
            generating.set(true);
            try {
                for (int i = 0; i < 3; i++) {
                    Object nativeScheme = scheme.newInstance(seeds[i], args[2], 1, args[3]);
                    args[4 + i] = palettes[i].get(material.invoke(nativeScheme));
                }
            } finally { generating.remove(); }
            return chain.proceed(args);
        });
        module.hook(controllerType.getDeclaredMethod("createOverlays", int.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    if (active == null) return chain.proceed();
                    if ((int) currentUser.invoke(userTracker.get(chain.getThisObject())) != 0
                            || !java.util.Objects.equals(sessionJson, themeJson())) {
                        active = null;
                        session = null;
                        return chain.proceed();
                    }
                    if (style.getInt(chain.getThisObject()) != 1) throw new IllegalStateException("TONAL_SPOT only");
                    constructing.set(active);
                    try { return chain.proceed(); }
                    finally { constructing.remove(); }
                });
        preferences = module.getRemotePreferences("palette_probe");
        seen.add(preferences.getString("request", ""));
        listener = (changed, key) -> {
            if (!key.equals("request")) return;
            String request = changed.getString(key, "");
            main.post(() -> accept(request));
        };
        preferences.registerOnSharedPreferenceChangeListener(listener);
        module.log(Log.INFO, "NothingAccentIcons", "Debug palette probe ready (shared owner/profile overlays)");
    }

    private void accept(String request) {
        if (request == null || seen.size() >= 12 || !seen.add(request)) return;
        try {
            int[] seeds = PaletteProbeRequest.parse(request, SystemClock.elapsedRealtime());
            if (seeds == null) {
                active = null;
                session = null;
            } else {
                if (active != null) throw new IllegalStateException("Existing probe session; restore first");
                sessionJson = themeJson();
                active = seeds;
                session = request;
                main.postDelayed(() -> {
                    if (request.equals(session)) {
                        active = null;
                        session = null;
                        try { regenerate(); }
                        catch (Exception error) { module.log(Log.ERROR, "NothingAccentIcons", "Palette watchdog restore failed", error); }
                    }
                }, 60000);
            }
            regenerate();
            module.log(Log.INFO, "NothingAccentIcons", "Palette probe regeneration requested; active=" + (active != null));
        } catch (Exception error) {
            module.log(Log.ERROR, "NothingAccentIcons", "Palette probe failed", error);
        }
    }

    private String themeJson() {
        return Settings.Secure.getString(application.getContentResolver(), "theme_customization_overlay_packages");
    }

    private void regenerate() throws Exception {
        // The stock controller keeps its own resource-vs-model check and profile policy.
        String json = themeJson();
        if (json == null || !new org.json.JSONObject(json).optBoolean("_nothing_accent_managed", false)) {
            throw new IllegalStateException("Existing managed palette required");
        }
        Object[] services = (Object[]) application.getClass().getMethod("getServices").invoke(application);
        for (Object controller : services) {
            if (controllerType.isInstance(controller)) {
                if ((int) currentUser.invoke(userTracker.get(controller)) != 0) throw new IllegalStateException("Owner must remain active");
                evaluate.invoke(controller, true);
                return;
            }
        }
        throw new IllegalStateException("Theme controller not ready");
    }
}
