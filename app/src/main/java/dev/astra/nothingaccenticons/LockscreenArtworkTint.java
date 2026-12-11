package dev.astra.nothingaccenticons;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import io.github.libxposed.api.XposedModule;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/** Firmware-specific decorative artwork only; no illumination, touch or auth hooks. */
final class LockscreenArtworkTint {
    static void clock(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        if (!TintSettings.enabled(ColorSettings.Group.LOCK_CLOCK)) return;
        Class<?> type = loader.loadClass("com.nothing.systemui.shared.clocks.view.NTClockView");
        LockscreenClockState state = new LockscreenClockState(type);
        Map<View, LastColorValue<Paint>> paints = Collections.synchronizedMap(new WeakHashMap<>());
        AtomicBoolean reported = new AtomicBoolean();
        Method draw = type.getDeclaredMethod("onDraw", Canvas.class);
        module.deoptimize(draw);
        module.hook(draw).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
            View view = (View) chain.getThisObject();
            // Keep the platform's dozing and screen-off rendering.
            if (state.inactive(view)
                    || view.getWidth() <= 0 || view.getHeight() <= 0) return chain.proceed();
            int shade = state.darkText(view)
                    ? android.R.color.system_accent1_700 : android.R.color.system_accent1_100;
            int color = TintSettings.color(ColorSettings.Group.LOCK_CLOCK,
                    AccentColors.resolve(view.getResources(), shade, null), shade);
            Paint paint = paints.computeIfAbsent(view, ignored -> new LastColorValue<>(LockscreenDraw::paint)).get(color);
            Object result = LockscreenDraw.draw((Canvas) chain.getArg(0),
                    new RectF(0, 0, view.getWidth(), view.getHeight()), paint, chain::proceed);
            if (reported.compareAndSet(false, true)) {
                module.log(Log.INFO, "NothingAccentIcons", "Nothing lockscreen clock draw matched: " + view.getClass().getSimpleName());
            }
            return result;
        });
    }

    static void fingerprintRing(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        var group = ColorSettings.Group.LOCK_RING;
        if (!TintSettings.enabled(group)) return;
        Class<?> owner = loader.loadClass("com.android.systemui.keyguard.ui.view.DeviceEntryIconView");
        Class<?> lottie = loader.loadClass("com.airbnb.lottie.LottieDrawable");
        // This drawable is registered as the fingerprint indicator in both normal and AOD states.
        var ring = owner.getDeclaredField("ntFpDrawable");
        var stateList = owner.getDeclaredField("animatedIconDrawable");
        ring.setAccessible(true);
        stateList.setAccessible(true);
        Map<Drawable, Ring> targets = Collections.synchronizedMap(new WeakHashMap<>());
        for (var constructor : owner.getDeclaredConstructors()) {
            if (constructor.getParameterCount() != 4) continue;
            module.hook(constructor).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object result = chain.proceed();
                View view = (View) chain.getThisObject();
                if (ring.get(view) instanceof Drawable indicator) {
                    targets.put(indicator, new Ring(new WeakReference<>(view), new LastColorValue<>(LockscreenDraw::paint)));
                }
                return result;
            });
        }
        AtomicBoolean reported = new AtomicBoolean();
        module.hook(lottie.getDeclaredMethod("draw", Canvas.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Drawable drawable = (Drawable) chain.getThisObject();
                    Ring target = targets.get(drawable);
                    View view = target == null ? null : target.owner().get();
                    if (view == null || drawable.getBounds().isEmpty()
                            || !(stateList.get(view) instanceof Drawable root) || root.getCurrent() != drawable) {
                        return chain.proceed();
                    }
                    int color = TintSettings.color(group, AccentColors.resolve(view.getContext(),
                            android.R.color.system_accent1_100), android.R.color.system_accent1_100);
                    Object result = LockscreenDraw.draw((Canvas) chain.getArg(0), new RectF(drawable.getBounds()),
                            target.paint().get(color), chain::proceed);
                    if (reported.compareAndSet(false, true)) module.log(Log.INFO, "NothingAccentIcons", "Fingerprint ring drawn with accent");
                    return result;
                });
    }

    private record Ring(WeakReference<View> owner, LastColorValue<Paint> paint) { }

    static void scanningDots(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        var group = ColorSettings.Group.LOCK_SCANNING;
        if (!TintSettings.enabled(group)) return;
        Class<?> owner = loader.loadClass("com.nothing.systemui.biometrics.NTUdfpsView");
        Class<?> animation = loader.loadClass("com.airbnb.lottie.LottieAnimationView");
        Class<?> keyPath = loader.loadClass("com.airbnb.lottie.model.KeyPath");
        Class<?> callback = loader.loadClass("com.airbnb.lottie.value.LottieValueCallback");
        var scanning = owner.getDeclaredField("mScanningAnimView");
        var keyguard = owner.getDeclaredField("mKeyguardShow");
        var dozing = owner.getDeclaredField("mIsDozing");
        scanning.setAccessible(true);
        keyguard.setAccessible(true);
        dozing.setAccessible(true);
        Object paths = keyPath.getConstructor(String[].class).newInstance((Object) new String[]{"**"});
        Object property = loader.loadClass("com.airbnb.lottie.LottieProperty").getField("COLOR_FILTER").get(null);
        Method add = animation.getMethod("addValueCallback", keyPath, Object.class, callback);
        var create = callback.getConstructor(Object.class);
        // Override only the decorative Lottie filter after firmware color changes or playback start.
        for (String name : new String[]{"updateFPColor", "startScanningAnimation"}) {
            Method method = owner.getDeclaredMethod(name);
            module.deoptimize(method);
            module.hook(method).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object result = chain.proceed();
                Object view = chain.getThisObject();
                if (scanning.get(view) instanceof View dots && (keyguard.getBoolean(view) || dozing.getBoolean(view))) {
                    int color = TintSettings.color(group, AccentColors.resolve(dots.getContext(),
                            android.R.color.system_accent1_100), android.R.color.system_accent1_100);
                    add.invoke(dots, paths, property, create.newInstance(
                            new android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN)));
                }
                return result;
            });
        }
    }
}
