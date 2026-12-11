package dev.astra.nothingaccenticons;

import android.graphics.drawable.Drawable;
import android.util.Log;
import android.widget.TextView;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** CoverView overwrites the picker palette when it binds or measures a folder. */
final class FolderCoverTint {
    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        Class<?> cover = loader.loadClass("com.nothing.launcher.folder.CoverView");
        Method getInfo = cover.getDeclaredMethod("getInfo");
        Field value = getInfo.getReturnType().getDeclaredField("coverValue");
        value.setAccessible(true);
        module.hook(cover.getDeclaredMethod("updateValue"))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    TextView view = (TextView) chain.getThisObject();
                    String coverValue = (String) value.get(getInfo.invoke(view));
                    if (TintSettings.enabled(ColorSettings.Group.FOLDERS) && ForegroundTint.isBuiltinFolderCover(coverValue)) {
                        Drawable icon = view.getCompoundDrawables()[1];
                        if (icon != null) {
                            icon.mutate().setTint(TintSettings.color(ColorSettings.Group.FOLDERS,
                                    TintSettings.launcherForeground(view.getContext().getColor(android.R.color.system_accent1_100)),
                                    android.R.color.system_accent1_100));
                        }
                    } else if (TintSettings.enabled(ColorSettings.Group.EMOJI)
                            && ForegroundTint.isFolderCoverText(coverValue, view.length() > 0)) {
                        view.setTextColor(TintSettings.color(ColorSettings.Group.EMOJI,
                                TintSettings.launcherForeground(view.getContext().getColor(android.R.color.system_accent1_100)),
                                android.R.color.system_accent1_100));
                    }
                    return result;
                });
        module.log(Log.INFO, "NothingAccentIcons", "Built-in folder cover hook installed");
    }
}
