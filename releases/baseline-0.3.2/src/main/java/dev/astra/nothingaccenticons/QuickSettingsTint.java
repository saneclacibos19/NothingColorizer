package dev.astra.nothingaccenticons;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.util.Log;
import android.view.View;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Recolors the light surfaces of the quick settings panel (active tiles, sliders) with the accent.
 * Only exact, light neutral resources of SystemUI are replaced; text and icons on them keep their colors.
 */
final class QuickSettingsTint {
    private static final String TAG = "NothingAccentIcons";
    private static final String PREFIX = "com.android.systemui:color/";
    // Each surface takes the accent shade that matches its stock neutral shade.
    private static final Map<String, Integer> SURFACES = Map.of(
            "qs_tile_active_background_color", android.R.color.system_accent1_100,
            "brightness_color_foreground", android.R.color.system_accent1_100,
            "volume_color_n1_100", android.R.color.system_accent1_100,
            "qs_page_indicator_active_color", android.R.color.system_accent1_100,
            "bluetooth_page_nothing_device_background_color", android.R.color.system_accent1_100,
            "bluetooth_page_icon_container_open_color", android.R.color.system_accent1_50);

    private final XposedModule module;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();

    private QuickSettingsTint(XposedModule module) { this.module = module; }

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        QuickSettingsTint tint = new QuickSettingsTint(module);
        module.hook(Resources.class.getDeclaredMethod("getColor", int.class, Resources.Theme.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    int color = (int) chain.proceed();
                    return WidgetTint.isLightNeutral(color) ? tint.tint((Resources) chain.getThisObject(),
                            (int) chain.getArg(0), color, (Resources.Theme) chain.getArg(1)) : color;
                });
        module.hook(Resources.class.getDeclaredMethod("getColorStateList", int.class, Resources.Theme.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    ColorStateList colors = (ColorStateList) chain.proceed();
                    return tint.tint((Resources) chain.getThisObject(), (int) chain.getArg(0), colors,
                            (Resources.Theme) chain.getArg(1));
                });
        module.hook(TypedArray.class.getDeclaredMethod("getColor", int.class, int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    int color = (int) chain.proceed();
                    if (!WidgetTint.isLightNeutral(color)) return color;
                    TypedArray array = (TypedArray) chain.getThisObject();
                    return tint.tint(array.getResources(), array.getResourceId((int) chain.getArg(0), 0), color, null);
                });
        module.hook(TypedArray.class.getDeclaredMethod("getColorStateList", int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    ColorStateList colors = (ColorStateList) chain.proceed();
                    if (colors == null || colors.isStateful() || !WidgetTint.isLightNeutral(colors.getDefaultColor())) {
                        return colors;
                    }
                    TypedArray array = (TypedArray) chain.getThisObject();
                    return tint.tint(array.getResources(), array.getResourceId((int) chain.getArg(0), 0), colors, null);
                });
        tint.hookBrightness(loader);
        module.log(Log.INFO, TAG, "Quick settings hooks installed");
    }

    /** The brightness fill is two stacked shape layers inside mProgressSliderDrawable, built in initialize(). */
    private void hookBrightness(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> slider = loader.loadClass("com.android.systemui.settings.brightness.BrightnessSliderView");
        Field layers = slider.getDeclaredField("mProgressSliderDrawable");
        layers.setAccessible(true);
        Method initialize = slider.getDeclaredMethod("initialize");
        // initialize() is private and small, so its callers may have inlined it.
        for (Method method : slider.getDeclaredMethods()) module.deoptimize(method);
        module.hook(initialize).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
            Object result = chain.proceed();
            if (!(layers.get(chain.getThisObject()) instanceof LayerDrawable stack)) return result;
            int accent = ((View) chain.getThisObject()).getContext().getColor(android.R.color.system_accent1_100);
            for (int i = 0; i < stack.getNumberOfLayers(); i++) {
                if (stack.getDrawable(i) instanceof GradientDrawable fill && fill.getColor() != null
                        && WidgetTint.isLightNeutral(fill.getColor().getDefaultColor())) {
                    ((GradientDrawable) fill.mutate()).setColor(WidgetTint.apply(fill.getColor().getDefaultColor(), accent));
                    report("brightness layer " + i);
                }
            }
            return result;
        });
    }

    private ColorStateList tint(Resources resources, int id, ColorStateList colors, Resources.Theme theme) {
        if (colors == null || colors.isStateful()) return colors;
        int color = colors.getDefaultColor();
        if (!WidgetTint.isLightNeutral(color)) return colors;
        int tinted = tint(resources, id, color, theme);
        return tinted == color ? colors : ColorStateList.valueOf(tinted);
    }

    /** Callers have already checked that the color is a light neutral. */
    private int tint(Resources resources, int id, int color, Resources.Theme theme) {
        if (id == 0) return color;
        try {
            String name = resources.getResourceName(id);
            Integer accent = name.startsWith(PREFIX) ? SURFACES.get(name.substring(PREFIX.length())) : null;
            if (accent == null) return color;
            int tinted = WidgetTint.apply(color, resources.getColor(accent, theme));
            report(name);
            return tinted;
        } catch (Resources.NotFoundException ignored) {
            return color;
        }
    }

    private void report(String name) {
        if (reported.add(name)) module.log(Log.INFO, TAG, "QS surface applied: " + name);
    }
}
