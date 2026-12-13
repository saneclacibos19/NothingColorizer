package dev.astra.nothingaccenticons;

import android.content.res.Resources;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import io.github.libxposed.api.XposedModule;

public class IconTintModule extends XposedModule {
    private static final String TAG = "NothingAccentIcons";
    private static final String LAUNCHER = "com.nothing.launcher";
    private static final String SYSTEM_UI = "com.android.systemui";
    private final AtomicBoolean reportedTint = new AtomicBoolean();
    private final AtomicBoolean reportedFailure = new AtomicBoolean();
    private final AtomicBoolean reportedWidget = new AtomicBoolean();
    private final AtomicBoolean ready = new AtomicBoolean();
    private ApplyCommands applyCommands;

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!param.isFirstPackage()) return;
        if (!SYSTEM_UI.equals(param.getPackageName()) && !LAUNCHER.equals(param.getPackageName())) return;
        // Vector can report a later resource-only APK loader as the first package again.
        if (SYSTEM_UI.equals(param.getPackageName())) {
            try { param.getClassLoader().loadClass("com.android.systemui.SystemUIApplication"); }
            catch (ClassNotFoundException error) { return; }
        }
        if (!ready.compareAndSet(false, true)) return;
        TintSettings.load(this);
        try { applyCommands = new ApplyCommands(this, param.getPackageName()); }
        catch (RuntimeException error) {
            log(Log.ERROR, TAG, "Automatic apply unavailable; target restart required", error);
        }
        try {
            hook(android.app.Application.class.getDeclaredMethod("attach", android.content.Context.class))
                    .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                        Object result = chain.proceed();
                        TintSettings.attach((android.app.Application) chain.getThisObject());
                        return result;
                    });
        } catch (ReflectiveOperationException error) { reportFailure(error); }
        if (SYSTEM_UI.equals(param.getPackageName())) {
            try { LockscreenDateTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Lockscreen date tint unavailable; keeping stock", error);
            }
            try { LockscreenArtworkTint.clock(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Lockscreen clock tint unavailable; keeping stock", error);
            }
            try { LockscreenChargingTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Lockscreen charging tint unavailable; keeping stock", error);
            }
            try { LockscreenArtworkTint.fingerprintRing(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Fingerprint ring tint unavailable; keeping stock", error);
            }
            try { LockscreenArtworkTint.scanningDots(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Fingerprint scanning dots tint unavailable; keeping stock", error);
            }
            try { LockPadlockTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.WARN, TAG, "Lock padlock tint unavailable; keeping stock", error);
            }
            try { FingerprintPromptTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Fingerprint prompt tint unavailable; keeping stock", error);
            }
            try { NativePaletteTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Native palette compatibility unavailable", error);
            }
            try { QuickSettingsTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) { reportFailure(error); }
            try { StatusBarTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Status bar tint unavailable", error);
            }
            try { ShadeHeaderTint.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Shade header tint unavailable", error);
            }
            return;
        }
        if (!LAUNCHER.equals(param.getPackageName())) return;
        if (TintSettings.hideWorkBadge()) {
            try { WorkBadge.install(this, param.getClassLoader()); }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                log(Log.ERROR, TAG, "Work badge hide unavailable; keeping stock badge", error);
            }
        }
        try {
            if (TintSettings.enabled(ColorSettings.Group.FOLDERS) || TintSettings.enabled(ColorSettings.Group.EMOJI)) {
                FolderCoverTint.install(this, param.getClassLoader());
            }
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            log(Log.ERROR, TAG, "Folder cover tint unavailable; keeping stock covers", error);
        }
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
            if (TintSettings.anyWidgetEnabled()) WidgetViews.install(this, param.getClassLoader());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            reportFailure(error);
        }
    }

    private int tint(Resources resources, int id, int original, Resources.Theme theme) {
        if (id == 0) return original;
        String name = resources.getResourceName(id);
        if (ForegroundTint.isNotificationDot(name)) {
            if (!TintSettings.enabled(ColorSettings.Group.NOTIFICATION_DOT)) return original;
            int tinted = WidgetTint.apply(original, TintSettings.color(ColorSettings.Group.NOTIFICATION_DOT,
                    TintSettings.accent(resources, android.R.color.system_accent1_100, theme),
                    android.R.color.system_accent1_100));
            log(Log.INFO, TAG, "Notification dot applied: " + name);
            return tinted;
        }
        if (ForegroundTint.isNavigationHandleResource(name)) {
            if (!TintSettings.enabled(ColorSettings.Group.NAVIGATION)) return original;
            int shade = name.endsWith("_light_color") ? android.R.color.system_accent1_100
                    : android.R.color.system_accent1_700;
            return WidgetTint.apply(original,
                    TintSettings.color(ColorSettings.Group.NAVIGATION, resources.getColor(shade, theme), shade));
        }
        if (ForegroundTint.isTargetResource(name)) {
            if (!TintSettings.enabled(ColorSettings.Group.ICONS)) return original;
            int resource = resources.getIdentifier("mono_color_foreground_color", "color", LAUNCHER);
            if (resource == 0) throw new IllegalStateException("Launcher accent resource missing");
            int tinted = ForegroundTint.apply(name, original, TintSettings.color(ColorSettings.Group.ICONS,
                    resources.getColor(resource, theme), android.R.color.system_accent1_100));
            if (reportedTint.compareAndSet(false, true)) {
                log(Log.INFO, TAG, "Foreground applied: " + Integer.toHexString(tinted));
            }
            return tinted;
        }
        if (!WidgetTint.shouldTint(name, original)) return original;
        WidgetKinds.Kind kind = WidgetKinds.resource(name);
        if (!TintSettings.widgetEnabled(kind)) return original;
        int tinted = WidgetTint.apply(original, TintSettings.widgetColor(kind,
                TintSettings.accent(resources, android.R.color.system_accent1_100, theme)));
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
        // Both picker states use the accent; never replace its background or emoji text palette.
        if (TintSettings.enabled(ColorSettings.Group.FOLDERS) && original != null && id != 0
                && ForegroundTint.isFolderCoverPalette(resources.getResourceName(id))) {
            return ColorStateList.valueOf(TintSettings.color(ColorSettings.Group.FOLDERS,
                    AccentColors.resolve(resources, android.R.color.system_accent1_100, theme),
                    android.R.color.system_accent1_100));
        }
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
