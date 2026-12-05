package dev.astra.nothingaccenticons;

import android.content.res.Resources;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import io.github.libxposed.api.XposedModule;

public final class IconTintModule extends XposedModule {
    private static final String TAG = "NothingAccentIcons";
    private static final String LAUNCHER = "com.nothing.launcher";
    private static final String SYSTEM_UI = "com.android.systemui";
    private final AtomicBoolean reportedTint = new AtomicBoolean();
    private final AtomicBoolean reportedFailure = new AtomicBoolean();
    private final AtomicBoolean reportedWidget = new AtomicBoolean();

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!param.isFirstPackage()) return;
        if (SYSTEM_UI.equals(param.getPackageName())) {
            try { QuickSettingsTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) { reportFailure(error); }
            return;
        }
        if (!LAUNCHER.equals(param.getPackageName())) return;
        try {
            // Hook the resource read: ART can inline the launcher's palette helper methods.
            Method getColor = Resources.class.getDeclaredMethod("getColor", int.class, Resources.Theme.class);
            hook(getColor).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object original = chain.proceed();
                try {
                    Resources resources = (Resources) chain.getThisObject();
                    return tint(resources, (int) chain.getArg(0), (int) original,
                            (Resources.Theme) chain.getArg(1));
                } catch (RuntimeException | LinkageError error) {
                    reportFailure(error);
                    return original;
                }
            });
            log(Log.INFO, TAG, "Launcher foreground hook installed");
            installWidgetColors();
            WidgetViews.install(this, param.getClassLoader());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            reportFailure(error);
        }
    }

    private int tint(Resources resources, int id, int original, Resources.Theme theme) {
        if (id == 0) return original;
        String name = resources.getResourceName(id);
        if (ForegroundTint.isNavigationHandleResource(name)) {
            int shade = name.endsWith("_light_color") ? android.R.color.system_accent1_100
                    : android.R.color.system_accent1_700;
            return WidgetTint.apply(original, resources.getColor(shade, theme));
        }
        if (ForegroundTint.isTargetResource(name)) {
            int resource = resources.getIdentifier("mono_color_foreground_color", "color", LAUNCHER);
            if (resource == 0) throw new IllegalStateException("Launcher accent resource missing");
            int tinted = ForegroundTint.apply(name, original, resources.getColor(resource, theme));
            if (reportedTint.compareAndSet(false, true)) {
                log(Log.INFO, TAG, "Foreground applied: " + Integer.toHexString(tinted));
            }
            return tinted;
        }
        if (!WidgetTint.shouldTint(name, original)) return original;
        int tinted = WidgetTint.apply(original, resources.getColor(android.R.color.system_accent1_100, theme));
        if (reportedWidget.compareAndSet(false, true)) {
            log(Log.INFO, TAG, "Widget foreground applied: " + name + " -> " + Integer.toHexString(tinted));
        }
        return tinted;
    }

    private void installWidgetColors() throws NoSuchMethodException {
        hook(Resources.class.getDeclaredMethod("getColorStateList", int.class, Resources.Theme.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    ColorStateList original = (ColorStateList) chain.proceed();
                    return tintList((Resources) chain.getThisObject(), (int) chain.getArg(0),
                            original, (Resources.Theme) chain.getArg(1));
                });
        hook(TypedArray.class.getDeclaredMethod("getColor", int.class, int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object original = chain.proceed();
                    TypedArray array = (TypedArray) chain.getThisObject();
                    return tint(array.getResources(), array.getResourceId((int) chain.getArg(0), 0),
                            (int) original, null);
                });
        hook(TypedArray.class.getDeclaredMethod("getColorStateList", int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    ColorStateList original = (ColorStateList) chain.proceed();
                    TypedArray array = (TypedArray) chain.getThisObject();
                    return tintList(array.getResources(), array.getResourceId((int) chain.getArg(0), 0),
                            original, null);
                });
        log(Log.INFO, TAG, "Widget color hooks installed (Nothing Widgets and Weather only)");
    }

    private ColorStateList tintList(Resources resources, int id, ColorStateList original, Resources.Theme theme) {
        // Keep stateful controls intact instead of losing disabled/pressed states.
        if (original == null || original.isStateful()) return original;
        int color = original.getDefaultColor();
        int tinted = tint(resources, id, color, theme);
        return tinted == color ? original : ColorStateList.valueOf(tinted);
    }

    private void reportFailure(Throwable error) {
        if (reportedFailure.compareAndSet(false, true)) {
            log(Log.ERROR, TAG, "Tint unavailable; keeping stock icons", error);
        }
    }
}
