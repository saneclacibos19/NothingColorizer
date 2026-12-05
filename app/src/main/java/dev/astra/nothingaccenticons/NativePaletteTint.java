package dev.astra.nothingaccenticons;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.json.JSONObject;

/** Nothing can disable MONET while still observing the native theme setting. */
final class NativePaletteTint {
    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        Class<?> type = loader.loadClass("com.android.systemui.theme.ThemeOverlayController");
        Field context = type.getDeclaredField("mContext");
        Field monet = type.getDeclaredField("mIsMonetEnabled");
        context.setAccessible(true); monet.setAccessible(true);
        Method evaluate = type.getDeclaredMethod("reevaluateSystemTheme", boolean.class);
        evaluate.setAccessible(true);
        module.deoptimize(evaluate);
        module.deoptimize(type.getDeclaredMethod("updateThemeOverlays"));
        // Serialized per controller; one final evaluation regenerates the original seed on rollback.
        NativePaletteGuard guard = new NativePaletteGuard(monet);
        module.hook(evaluate).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
            Object controller = chain.getThisObject();
            Context ctx = (Context) context.get(controller);
            return guard.evaluate(controller, () -> managed(ctx), chain::proceed);
        });
        module.hook(type.getDeclaredMethod("start"))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    if (managed((Context) context.get(chain.getThisObject()))) {
                        evaluate.invoke(chain.getThisObject(), true);
                    }
                    return result;
                });
        module.log(Log.INFO, "NothingAccentIcons", "Native palette compatibility hook installed");
    }

    private static boolean managed(Context context) {
        try {
            String text = Settings.Secure.getString(context.getContentResolver(), "theme_customization_overlay_packages");
            return text != null && new JSONObject(text).optBoolean("_nothing_accent_managed", false);
        } catch (org.json.JSONException error) { return false; }
    }
}
