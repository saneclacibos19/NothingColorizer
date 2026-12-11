package dev.astra.nothingaccenticons;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Method;

/** Colors selected lockscreen prompts at the view boundary; does not edit biometric state. */
final class FingerprintPromptTint {
    private FingerprintPromptTint() { }

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        boolean fingerprint = TintSettings.enabled(ColorSettings.Group.LOCK_FINGERPRINT);
        boolean unlock = TintSettings.enabled(ColorSettings.Group.LOCK_UNLOCK);
        if (!fingerprint && !unlock) return;
        Class<?> indication = loader.loadClass("com.android.systemui.keyguard.KeyguardIndication");
        Class<?> indicationView = loader.loadClass("com.android.systemui.statusbar.phone.KeyguardIndicationTextView");
        Class<?> messageView = loader.loadClass("com.android.keyguard.KeyguardMessageArea");
        hook(module, indicationView.getDeclaredMethod("switchIndication", CharSequence.class, indication, boolean.class, Runnable.class),
                fingerprint, unlock);
        if (fingerprint) hook(module, messageView.getDeclaredMethod("setMessage", CharSequence.class, boolean.class), true, false);
    }

    private static void hook(XposedModule module, Method method, boolean fingerprint, boolean unlock) {
        module.hook(method).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
            CharSequence original = (CharSequence) chain.getArg(0);
            Context context = ((View) chain.getThisObject()).getContext();
            ColorSettings.Group group;
            if (unlock && matchesUnlock(context, original)) group = ColorSettings.Group.LOCK_UNLOCK;
            else if (fingerprint && matches(context, original)) group = ColorSettings.Group.LOCK_FINGERPRINT;
            else return chain.proceed();
            int color = TintSettings.color(group,
                    AccentColors.resolve(context, android.R.color.system_accent1_100),
                    android.R.color.system_accent1_100);
            SpannableString styled = new SpannableString(original);
            styled.setSpan(new ForegroundColorSpan(color), 0, styled.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            Object[] args = chain.getArgs().toArray();
            args[0] = styled;
            return chain.proceed(args);
        });
    }

    static boolean matches(Context context, CharSequence message) {
        if (TextUtils.isEmpty(message)) return false;
        String text = message.toString();
        int newline = text.indexOf('\n');
        String title = newline == -1 ? text : text.substring(0, newline).stripTrailing();
        if (title.equals("Удерживайте дольше") || title.equals("Hold longer")) return true;
        return matchesResource(context, title, "kg_fp_not_recognized", "com.android.systemui")
                || matchesResource(context, title, "fingerprint_error_not_match", "android")
                || matchesResource(context, title, "fingerprint_udfps_error_not_match", "android");
    }

    static boolean matchesUnlock(Context context, CharSequence message) {
        return !TextUtils.isEmpty(message) && (matchesResource(context, message, "keyguard_unlock", "com.android.systemui")
                || matchesResource(context, message, "keyguard_face_successful_unlock_swipe", "com.android.systemui"));
    }

    private static boolean matchesResource(Context context, CharSequence message, String name, String pkg) {
        int id = context.getResources().getIdentifier(name, "string", pkg);
        return id != 0 && TextUtils.equals(message, context.getText(id));
    }
}
