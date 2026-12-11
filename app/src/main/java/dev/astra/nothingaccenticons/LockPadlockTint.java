package dev.astra.nothingaccenticons;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Method;

/** The lock-screen padlock has locked and unlocked glyphs; both follow the chosen colour. */
final class LockPadlockTint {
    private LockPadlockTint() {}

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        if (!TintSettings.enabled(ColorSettings.Group.LOCK_PADLOCK)) return;
        Class<?> lock = loader.loadClass("com.android.systemui.statusbar.phone.LockIcon");
        // The constructor tint survives later drawable swaps for both padlock states.
        for (java.lang.reflect.Constructor<?> constructor : lock.getDeclaredConstructors()) {
            module.deoptimize(constructor);
            module.hook(constructor).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object result = chain.proceed();
                if (chain.getThisObject() instanceof ImageView icon) {
                    icon.setImageTintList(ColorStateList.valueOf(TintSettings.color(
                            ColorSettings.Group.LOCK_PADLOCK,
                            AccentColors.resolve(icon.getContext(), android.R.color.system_accent1_100),
                            android.R.color.system_accent1_100)));
                }
                return result;
            });
        }
        Method updateColor = lock.getDeclaredMethod("updateColor", int.class);
        module.deoptimize(updateColor);
        module.hook(updateColor).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
            View padlock = (View) chain.getThisObject();
            int accent = TintSettings.color(ColorSettings.Group.LOCK_PADLOCK,
                    AccentColors.resolve(padlock.getContext(), android.R.color.system_accent1_100),
                    android.R.color.system_accent1_100);
            Object result = chain.proceed(new Object[]{accent});
            // Both the locked and the unlocked glyph are drawn from animated drawables.
            if (padlock instanceof ImageView icon) icon.setImageTintList(ColorStateList.valueOf(accent));
            return result;
        });
    }
}
