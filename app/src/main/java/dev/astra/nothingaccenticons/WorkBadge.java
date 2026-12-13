package dev.astra.nothingaccenticons;

import android.content.Context;
import android.graphics.Path;
import android.util.Log;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Drops the work-profile badge the launcher draws over an app icon. BitmapInfo.getBadgeDrawable
 * builds every icon badge — instant, work, private — so the work flag is what identifies ours.
 */
final class WorkBadge {
    private static final int WORK = 1;
    private WorkBadge() { }

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        Class<?> info = loader.loadClass("com.android.launcher3.icons.BitmapInfo");
        Field flags = info.getDeclaredField("flags");
        Method badge = info.getDeclaredMethod("getBadgeDrawable",
                Context.class, boolean.class, boolean.class, Path.class, String.class);
        // The drawable setup calls this private method from the same class, where ART can inline it.
        for (Method caller : info.getDeclaredMethods()) {
            if (caller.getName().equals("applyFlags") || caller.getName().equals("getBadgeDrawable")) {
                module.deoptimize(caller);
            }
        }
        module.hook(badge).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
            if ((flags.getInt(chain.getThisObject()) & WORK) != 0) return null;
            return chain.proceed();
        });
        module.log(Log.INFO, "NothingAccentIcons", "Work profile badge hidden");
    }
}
