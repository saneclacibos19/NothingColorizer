package dev.astra.nothingaccenticons;

import android.content.res.ColorStateList;
import android.util.Log;
import android.widget.TextView;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/** Tracks the native battery indication object; never identifies messages by personal text. */
final class LockscreenChargingTint {
    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        if (!TintSettings.enabled(ColorSettings.Group.LOCK_CHARGING)) return;
        Class<?> controller = loader.loadClass("com.android.systemui.keyguard.KeyguardIndicationRotateTextViewController");
        Class<?> indication = loader.loadClass("com.android.systemui.keyguard.KeyguardIndication");
        Class<?> view = loader.loadClass("com.android.systemui.statusbar.phone.KeyguardIndicationTextView");
        int battery = controller.getField("INDICATION_TYPE_BATTERY").getInt(null);
        Field info = view.getDeclaredField("mKeyguardIndicationInfo");
        Field dozing = controller.getDeclaredField("mIsDozing");
        info.setAccessible(true); dozing.setAccessible(true);
        Method nativeColor = indication.getMethod("getTextColor");
        Map<Object, WeakReference<Object>> batteryMessages = Collections.synchronizedMap(new WeakHashMap<>());
        module.hook(controller.getDeclaredMethod("updateIndication", int.class, indication, boolean.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object message = chain.getArg(1);
                    if (message != null) {
                        if ((int) chain.getArg(0) == battery) batteryMessages.put(message, new WeakReference<>(chain.getThisObject()));
                        else batteryMessages.remove(message);
                    }
                    return chain.proceed();
                });
        AtomicBoolean reported = new AtomicBoolean();
        module.hook(view.getDeclaredMethod("setNextIndication"))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    TextView text = (TextView) chain.getThisObject();
                    Object message = info.get(text);
                    WeakReference<Object> saved = message == null ? null : batteryMessages.get(message);
                    Object owner = saved == null ? null : saved.get();
                    if (owner == null || dozing.getBoolean(owner)) return result;
                    ColorStateList colors = (ColorStateList) nativeColor.invoke(message);
                    if (colors == null || colors.isStateful()) return result;
                    int original = colors.getDefaultColor();
                    int shade = StatusBarColors.foregroundShade(original);
                    if (shade == 0) return result;
                    int resource = shade == 100 ? android.R.color.system_accent1_100 : android.R.color.system_accent1_700;
                    int color = TintSettings.color(ColorSettings.Group.LOCK_CHARGING,
                            AccentColors.resolve(text.getContext(), resource), resource);
                    if (apply(text, true, original, color) && reported.compareAndSet(false, true)) {
                        module.log(Log.INFO, "NothingAccentIcons", "Lockscreen battery indication matched; charging text color applied");
                    }
                    return result;
                });
    }

    static boolean apply(TextView text, boolean battery, int original, int color) {
        if (!battery || StatusBarColors.foregroundShade(original) == 0 || text.getTextColors().isStateful()) return false;
        text.setTextColor(WidgetTint.apply(original, color));
        return true;
    }
}
