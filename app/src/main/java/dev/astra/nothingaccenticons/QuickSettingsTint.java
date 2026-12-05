package dev.astra.nothingaccenticons;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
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
    private static final Map<String, Integer> SURFACES = Map.ofEntries(
            Map.entry("qs_tile_active_background_color", android.R.color.system_accent1_100),
            Map.entry("brightness_color_foreground", android.R.color.system_accent1_100),
            Map.entry("volume_color_n1_100", android.R.color.system_accent1_100),
            Map.entry("volume_slider_color", android.R.color.system_accent1_100),
            Map.entry("volume_select_bg_color", android.R.color.system_accent1_100),
            Map.entry("volume_drawer_icon_color", android.R.color.system_accent1_100),
            Map.entry("qs_page_indicator_active_color", android.R.color.system_accent1_100),
            Map.entry("bluetooth_page_nothing_device_background_color", android.R.color.system_accent1_100),
            Map.entry("bluetooth_page_icon_container_open_color", android.R.color.system_accent1_100),
            Map.entry("status_bar_clock_color", android.R.color.system_accent1_100),
            Map.entry("qs_status_bar_icon_color", android.R.color.system_accent1_100));

    // Solid icons inside these containers invert against the accent, so the container is a
    // darker tone of the accent instead of the accent itself.
    private static final Set<String> DARKER = Set.of("bluetooth_page_icon_container_open_color");
    private static final int DARKER_PERCENT = 90;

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
        if (TintSettings.enabled(ColorSettings.Group.BRIGHTNESS)) tint.hookBrightness(loader);
        if (TintSettings.enabled(ColorSettings.Group.VOLUME)) tint.hookVolume(loader);
        module.log(Log.INFO, TAG, "Quick settings hooks installed");
    }

    /** XML aliases bypass the resource whitelist; tint the fill once when each row is built. */
    private void hookVolume(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> dialog = loader.loadClass("com.nothing.systemui.volume.VolumeDialogImplEx");
        Class<?> row = loader.loadClass("com.android.systemui.volume.VolumeDialogImpl$VolumeRow");
        Field solid = row.getDeclaredField("sliderProgressSolid");
        solid.setAccessible(true);
        Field context = dialog.getDeclaredField("mContext");
        context.setAccessible(true);
        module.hook(dialog.getDeclaredMethod("setupSeekbar", row, int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    tintVolumeShape(solid.get(chain.getArg(0)),
                            (android.content.Context) context.get(chain.getThisObject()), "volume row fill");
                    return result;
                });
        Class<?> base = loader.loadClass("com.android.systemui.volume.VolumeDialogImpl");
        Field baseContext = accessibleField(base, "mContext");
        // Initial rows do not go through Nothing's setupSeekbar (only replacement drawables do).
        module.hook(base.getDeclaredMethod("initRow", row, int.class, int.class, int.class, boolean.class, boolean.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    tintVolumeShape(solid.get(chain.getArg(0)),
                            (android.content.Context) baseContext.get(chain.getThisObject()), "volume initial row fill");
                    return result;
                });
        Field expanded = accessibleField(base, "mIsRingerDrawerOpen");
        Field inactive = accessibleField(base, "mVolumeRowIconColor");
        Field rowIcon = accessibleField(row, "icon");
        Field slider = accessibleField(row, "slider");
        module.hook(base.getDeclaredMethod("updateVolumeRowTintH", row, boolean.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    Object volumeRow = chain.getArg(0);
                    if (rowIcon.get(volumeRow) instanceof ImageView icon && slider.get(volumeRow) instanceof View seekbar) {
                        ColorStateList colors = icon.getImageTintList();
                        if (colors != null && colors.isStateful()) return result;
                        int stock = inactive.getInt(chain.getThisObject());
                        int current = colors == null ? stock : colors.getDefaultColor();
                        int accent = TintSettings.color(ColorSettings.Group.VOLUME,
                                AccentColors.resolve(icon.getContext(), android.R.color.system_accent1_100));
                        int tinted = VolumeColors.rowIcon(current, stock, accent,
                                expanded.getBoolean(chain.getThisObject()), (boolean) chain.getArg(1), seekbar.isEnabled());
                        if (current != tinted) icon.setImageTintList(ColorStateList.valueOf(tinted));
                    }
                    return result;
                });
        Field selected = base.getDeclaredField("mSelectedRingerContainer");
        selected.setAccessible(true);
        Field selectedIcon = accessibleField(base, "mSelectedRingerIcon");
        Field ringerIcon = accessibleField(base, "mRingerIcon");
        Field captionsIcon = accessibleField(base, "mODICaptionsIcon");
        module.hook(base.getDeclaredMethod("initDialog", int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    if (selected.get(chain.getThisObject()) instanceof View view) {
                        tintVolumeShape(view.getBackground(), view.getContext(), "volume ringer selection");
                        int accent = TintSettings.color(ColorSettings.Group.VOLUME,
                                AccentColors.resolve(view.getContext(), android.R.color.system_accent1_100));
                        tintVolumeIcon(selectedIcon.get(chain.getThisObject()), accent);
                        tintVolumeIcon(ringerIcon.get(chain.getThisObject()), accent);
                        tintVolumeIcon(captionsIcon.get(chain.getThisObject()), accent);
                    }
                    return result;
                });
    }

    private static Field accessibleField(Class<?> type, String name) throws NoSuchFieldException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void tintVolumeIcon(Object view, int accent) {
        if (view instanceof ImageView icon) icon.setImageTintList(ColorStateList.valueOf(accent));
    }

    private void tintVolumeShape(Object drawable, android.content.Context context, String name) {
        if (drawable instanceof GradientDrawable fill && fill.getColor() != null
                && WidgetTint.isLightNeutral(fill.getColor().getDefaultColor())) {
            int accent = TintSettings.color(ColorSettings.Group.VOLUME,
                    AccentColors.resolve(context, android.R.color.system_accent1_100));
            ((GradientDrawable) fill.mutate()).setColor(WidgetTint.apply(fill.getColor().getDefaultColor(), accent));
            report(name);
        }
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
            int accent = TintSettings.color(ColorSettings.Group.BRIGHTNESS,
                    AccentColors.resolve(((View) chain.getThisObject()).getContext(), android.R.color.system_accent1_100));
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
            ColorSettings.Group group = surfaceGroup(name.substring(PREFIX.length()));
            if (!TintSettings.enabled(group)) return color;
            int tinted = WidgetTint.apply(color, shade(name.substring(PREFIX.length()),
                    TintSettings.color(group, AccentColors.resolve(resources, accent, theme))));
            report(name);
            return tinted;
        } catch (Resources.NotFoundException ignored) {
            return color;
        }
    }

    private static int shade(String entry, int accent) {
        return DARKER.contains(entry) ? WidgetTint.darken(accent, DARKER_PERCENT) : accent;
    }

    private void report(String name) {
        if (reported.add(name)) module.log(Log.INFO, TAG, "QS surface applied: " + name);
    }

    private static ColorSettings.Group surfaceGroup(String name) {
        if (name.startsWith("volume_")) return ColorSettings.Group.VOLUME;
        if (name.startsWith("brightness_")) return ColorSettings.Group.BRIGHTNESS;
        if (name.equals("status_bar_clock_color") || name.equals("qs_status_bar_icon_color")) return ColorSettings.Group.HEADER;
        if (name.equals("light_mode_icon_color_single_tone")) return ColorSettings.Group.STATUS;
        return ColorSettings.Group.QS;
    }
}
