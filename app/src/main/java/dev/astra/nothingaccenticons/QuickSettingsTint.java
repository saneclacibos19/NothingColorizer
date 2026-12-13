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
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String PREFIX = SYSTEM_UI + ":color/";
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
            Map.entry("qs_status_bar_icon_color", android.R.color.system_accent1_100),
            Map.entry("qs_footer_button_color", android.R.color.system_accent1_100));

    // Solid icons inside these containers invert against the accent, so the container is a
    // darker tone of the accent instead of the accent itself.
    private static final Set<String> DARKER = Set.of("bluetooth_page_icon_container_open_color");
    // The shade's own status bar row: its tone follows the light/dark theme.
    private static final Set<String> DARKER_STATUS = Set.of("status_bar_clock_color", "qs_status_bar_icon_color");
    private static final int DARKER_PERCENT = 90;

    private final XposedModule module;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();

    private QuickSettingsTint(XposedModule module) { this.module = module; }

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        QuickSettingsTint tint = new QuickSettingsTint(module);
        // A themed palette can resolve a whitelisted surface to a tinted colour such as #c0caf5,
        // which is not a "light neutral"; the resource id decides, not the colour.
        module.hook(Resources.class.getDeclaredMethod("getColor", int.class, Resources.Theme.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    int color = (int) chain.proceed();
                    Resources resources = (Resources) chain.getThisObject();
                    int id = (int) chain.getArg(0);
                    return tint.surface(resources, id) || WidgetTint.isLightNeutral(color)
                            ? tint.tint(resources, id, color, (Resources.Theme) chain.getArg(1)) : color;
                });
        module.hook(Resources.class.getDeclaredMethod("getColorStateList", int.class, Resources.Theme.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    ColorStateList colors = (ColorStateList) chain.proceed();
                    Resources resources = (Resources) chain.getThisObject();
                    int id = (int) chain.getArg(0);
                    return tint.tint(resources, id, colors, (Resources.Theme) chain.getArg(1));
                });
        module.hook(TypedArray.class.getDeclaredMethod("getColor", int.class, int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    int color = (int) chain.proceed();
                    TypedArray array = (TypedArray) chain.getThisObject();
                    Resources resources = array.getResources();
                    int id = array.getResourceId((int) chain.getArg(0), 0);
                    return tint.surface(resources, id) || WidgetTint.isLightNeutral(color)
                            ? tint.tint(resources, id, color, null) : color;
                });
        module.hook(TypedArray.class.getDeclaredMethod("getColorStateList", int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    ColorStateList colors = (ColorStateList) chain.proceed();
                    if (colors == null || colors.isStateful()) return colors;
                    TypedArray array = (TypedArray) chain.getThisObject();
                    Resources resources = array.getResources();
                    int id = array.getResourceId((int) chain.getArg(0), 0);
                    if (!tint.surface(resources, id) && !WidgetTint.isLightNeutral(colors.getDefaultColor())) {
                        return colors;
                    }
                    return tint.tint(resources, id, colors, null);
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
                                AccentColors.resolve(icon.getContext(), android.R.color.system_accent1_100),
                                android.R.color.system_accent1_100);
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
                                AccentColors.resolve(view.getContext(), android.R.color.system_accent1_100),
                                android.R.color.system_accent1_100);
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
        // The fill is this element's own surface; a themed palette can make it #c0caf5, which is
        // not a "light neutral", so the colour is not tested here.
        if (drawable instanceof GradientDrawable fill && fill.getColor() != null) {
            int accent = TintSettings.color(ColorSettings.Group.VOLUME,
                    AccentColors.resolve(context, android.R.color.system_accent1_100),
                    android.R.color.system_accent1_100);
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
                    AccentColors.resolve(((View) chain.getThisObject()).getContext(), android.R.color.system_accent1_100),
                    android.R.color.system_accent1_100);
            for (int i = 0; i < stack.getNumberOfLayers(); i++) {
                if (stack.getDrawable(i) instanceof GradientDrawable fill && fill.getColor() != null) {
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
        if (!surface(resources, id) && !WidgetTint.isLightNeutral(color)) return colors;
        int tinted = tint(resources, id, color, theme);
        return tinted == color ? colors : ColorStateList.valueOf(tinted);
    }

    private final Set<Integer> surfaceIds = ConcurrentHashMap.newKeySet();
    private volatile boolean resolved;

    /** Whitelisted surfaces by id: one set lookup per read, no name or chroma test. */
    private boolean surface(Resources resources, int id) {
        if (id == 0) return false;
        if (!resolved) {
            synchronized (surfaceIds) {
                if (!resolved) {
                    for (String entry : SURFACES.keySet()) {
                        int known = resources.getIdentifier(entry, "color", SYSTEM_UI);
                        if (known != 0) surfaceIds.add(known);
                    }
                    resolved = true;
                }
            }
        }
        return surfaceIds.contains(id);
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
            // The shade's status bar row follows the theme, not the app behind it: the themed
            // palette can return a light colour in both modes, so the night flag decides the tone.
            int tone = DARKER_STATUS.contains(name.substring(PREFIX.length()))
                    && !resources.getConfiguration().isNightModeActive()
                    ? android.R.color.system_accent1_700 : accent;
            int tinted = WidgetTint.apply(color, shade(name.substring(PREFIX.length()),
                    TintSettings.adaptiveColor(group, AccentColors.resolve(resources, tone, theme), tone)));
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
