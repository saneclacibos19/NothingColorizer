package dev.astra.nothingaccenticons;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.util.Log;
import android.widget.TextView;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The shade header clock and date, and the battery percentage, are plain TextViews: tint by id. */
final class ShadeHeaderTint {
    private static final String TAG = "NothingAccentIcons";
    private final XposedModule module;
    private final Map<Integer, ColorSettings.Group> ids = new ConcurrentHashMap<>();
    private volatile boolean resolved;

    private ShadeHeaderTint(XposedModule module) { this.module = module; }

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        ShadeHeaderTint tint = new ShadeHeaderTint(module);
        for (Method method : TextView.class.getDeclaredMethods()) {
            if (!method.getName().equals("setTextColor") || method.getParameterCount() != 1) continue;
            boolean plain = method.getParameterTypes()[0] == int.class;
            if (!plain && method.getParameterTypes()[0] != ColorStateList.class) continue;
            module.hook(method).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                TextView view = (TextView) chain.getThisObject();
                int color = tint.color(view);
                if (color == 0) return chain.proceed();
                return chain.proceed(new Object[]{plain ? color : ColorStateList.valueOf(color)});
            });
        }
        module.log(Log.INFO, TAG, "Shade header hooks installed");
    }

    /** 0 leaves the call alone: another view, or the element is stock. */
    private int color(TextView view) {
        ColorSettings.Group group = group(view);
        if (group == null || !TintSettings.enabled(group)) return 0;
        Resources resources = view.getResources();
        int shade = android.R.color.system_accent1_100;
        return TintSettings.color(group, TintSettings.accent(resources, shade, view.getContext().getTheme()), shade);
    }

    private ColorSettings.Group group(TextView view) {
        if (view.getId() == 0) return null;
        if (!resolved) resolve(view.getResources());
        return ids.get(view.getId());
    }

    private synchronized void resolve(Resources resources) {
        if (resolved) return;
        ids.put(resources.getIdentifier("clock", "id", "com.android.systemui"), ColorSettings.Group.HEADER);
        ids.put(resources.getIdentifier("date", "id", "com.android.systemui"), ColorSettings.Group.HEADER);
        ids.put(resources.getIdentifier("battery_percentage_view", "id", "com.android.systemui"),
                ColorSettings.Group.BATTERY);
        ids.remove(0);
        resolved = true;
    }
}
