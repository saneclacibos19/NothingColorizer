package dev.astra.nothingaccenticons;

import android.net.Uri;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.TextView;
import android.text.Spanned;
import android.text.style.ImageSpan;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/** Slice rows share a class; only the provider's exact date URI is eligible. */
final class LockscreenDateTint {
    private static final Uri DATE = Uri.parse("content://com.android.systemui.keyguard/date");
    private static final Uri ALARM = Uri.parse("content://com.android.systemui.keyguard/alarm");

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        if (!TintSettings.enabled(ColorSettings.Group.LOCK_DATE) && !TintSettings.enabled(ColorSettings.Group.LOCK_ALARM)) return;
        Class<?> type = loader.loadClass("com.android.keyguard.KeyguardSliceView");
        Field row = type.getDeclaredField("mRow");
        Field doze = type.getDeclaredField("mDarkAmount");
        Method nativeColor = type.getDeclaredMethod("getTextColor");
        nativeColor.setAccessible(true);
        row.setAccessible(true);
        doze.setAccessible(true);
        AtomicBoolean reported = new AtomicBoolean(), reportedAlarm = new AtomicBoolean();
        for (Method method : type.getDeclaredMethods()) {
            if (!method.getName().equals("showSlice") && !method.getName().equals("updateTextColors")) continue;
            module.deoptimize(method);
            module.hook(method).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object result = chain.proceed();
                if (doze.getFloat(chain.getThisObject()) != 0f) return result;
                if (row.get(chain.getThisObject()) instanceof ViewGroup items) {
                    int original = (int) nativeColor.invoke(chain.getThisObject());
                    for (ColorSettings.Group group : new ColorSettings.Group[]{ColorSettings.Group.LOCK_DATE, ColorSettings.Group.LOCK_ALARM}) {
                        if (!TintSettings.enabled(group)) continue;
                        int light = TintSettings.color(group, AccentColors.resolve(items.getContext(),
                                android.R.color.system_accent1_100), android.R.color.system_accent1_100);
                        int dark = TintSettings.color(group, AccentColors.resolve(items.getContext(),
                                android.R.color.system_accent1_700), android.R.color.system_accent1_700);
                        boolean alarm = group == ColorSettings.Group.LOCK_ALARM;
                        int count = apply(items, original, light, dark, alarm ? ALARM : DATE);
                        if (count > 0 && (alarm ? reportedAlarm : reported).compareAndSet(false, true)) {
                            module.log(Log.INFO, "NothingAccentIcons", "Lockscreen " + (alarm ? "alarm" : "date") + " URI matched; color applied");
                        }
                    }
                }
                return result;
            });
        }
    }

    static int apply(ViewGroup row, int original, int light, int dark) {
        return apply(row, original, light, dark, DATE);
    }

    static int applyAlarm(ViewGroup row, int original, int light, int dark) {
        return apply(row, original, light, dark, ALARM);
    }

    private static int apply(ViewGroup row, int original, int light, int dark, Uri target) {
        int brightness = 299 * ((original >> 16) & 255) + 587 * ((original >> 8) & 255) + 114 * (original & 255);
        int tinted = WidgetTint.apply(original, brightness < 128000 ? dark : light);
        int count = 0;
        for (int i = 0; i < row.getChildCount(); i++) {
            if (!(row.getChildAt(i) instanceof TextView text) || !target.equals(text.getTag())
                    || text.getTextColors().isStateful()) continue;
            text.setTextColor(tinted);
            if (target.equals(ALARM) && text.getText() instanceof Spanned label) {
                for (ImageSpan span : label.getSpans(0, label.length(), ImageSpan.class)) {
                    span.getDrawable().mutate().setTint(tinted);
                }
            }
            count++;
        }
        return count;
    }
}
