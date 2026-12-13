package dev.astra.nothingaccenticons;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Collections;
import android.content.ComponentCallbacks;
import android.content.res.Configuration;
import android.os.Handler;
import android.os.Looper;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;

/** Updates native color palettes and color setters, not drawing or battery state logic. */
final class StatusBarTint {
    private final XposedModule module;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();
    private record Dispatcher(Context context, StatusBarPalette palette) { }
    private final Map<Object, Dispatcher> dispatchers = Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Object, Context> dualToneContexts = Collections.synchronizedMap(new WeakHashMap<>());
    private Method refreshDualTone;
    private boolean configurationRegistered;
    /** The background SystemUI reports for the status bar: dark means the icons must be light. */
    private static volatile boolean darkBackground = true;

    static boolean darkBackground() { return darkBackground; }

    private StatusBarTint(XposedModule module) { this.module = module; }

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        StatusBarTint tint = new StatusBarTint(module);
        if (TintSettings.enabled(ColorSettings.Group.STATUS)) {
            tint.hookDispatcher(loader);
            tint.hookDualTone(loader);
            tint.hookCarrier(loader);
        }
        tint.hookIconSetters(loader);
        if (TintSettings.enabled(ColorSettings.Group.BATTERY)) tint.hookBattery(loader);
        if (TintSettings.enabled(ColorSettings.Group.HEADER)) tint.hookHeaderText();
        module.log(Log.INFO, "NothingAccentIcons", "Status bar hooks installed");
    }

    /** Nothing reapplies these styles asynchronously, after the controller has set its colors. */
    private void hookHeaderText() throws NoSuchMethodException {
        module.hook(TextView.class.getDeclaredMethod("setTextAppearance", Context.class, int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    int style = (int) chain.getArg(1);
                    if (style == 0) return result;
                    TextView text = (TextView) chain.getThisObject();
                    ColorStateList colors = text.getTextColors();
                    if (colors.isStateful() || StatusBarColors.foregroundShade(colors.getDefaultColor()) == 0) return result;
                    String name;
                    try {
                        name = ((Context) chain.getArg(0)).getResources().getResourceName(style);
                    } catch (Resources.NotFoundException ignored) {
                        return result;
                    }
                    int original = colors.getDefaultColor();
                    if (StatusBarColors.headerTextShade(name, original) == 0) return result;
                    int tinted = foreground(text.getContext(), original, ColorSettings.Group.HEADER);
                    if (tinted != original) text.setTextColor(tinted);
                    report(name);
                    return result;
                });
    }

    private void hookDispatcher(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> type = loader.loadClass("com.android.systemui.statusbar.phone.DarkIconDispatcherImpl");
        Field light = field(type, "mLightModeIconColorSingleTone");
        Field dark = field(type, "mDarkModeIconColorSingleTone");
        Field intensity = field(type, "mDarkIntensity");
        Method applyIntensity = type.getDeclaredMethod("applyDarkIntensity", float.class);
        module.hook(applyIntensity).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
            Dispatcher saved = dispatchers.get(chain.getThisObject());
            darkBackground = (float) chain.getArg(0) >= 0.5f;
            if (saved != null) {
                int lightAccent = TintSettings.adaptiveColor(ColorSettings.Group.STATUS,
                        AccentColors.resolve(saved.context(), android.R.color.system_accent1_100),
                        android.R.color.system_accent1_100);
                int darkAccent = TintSettings.adaptiveColor(ColorSettings.Group.STATUS,
                        AccentColors.resolve(saved.context(), android.R.color.system_accent1_700),
                        android.R.color.system_accent1_700);
                light.setInt(chain.getThisObject(), saved.palette().light(lightAccent));
                dark.setInt(chain.getThisObject(), saved.palette().dark(darkAccent));
            }
            return chain.proceed();
        });
        for (Constructor<?> constructor : type.getDeclaredConstructors()) {
            if (constructor.getParameterCount() != 4 || constructor.getParameterTypes()[1] != Context.class) continue;
            module.hook(constructor).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object result = chain.proceed();
                Context context = ((Context) chain.getArg(1)).getApplicationContext();
                Object dispatcher = chain.getThisObject();
                dispatchers.put(dispatcher, new Dispatcher(context,
                        new StatusBarPalette(light.getInt(dispatcher), dark.getInt(dispatcher))));
                applyIntensity.invoke(dispatcher, intensity.getFloat(dispatcher));
                if (!configurationRegistered) {
                    configurationRegistered = true;
                    Handler main = new Handler(Looper.getMainLooper());
                    Runnable refresh = () -> {
                        Object[] tones;
                        synchronized (dualToneContexts) { tones = dualToneContexts.keySet().toArray(); }
                        for (Object tone : tones) {
                            try {
                                Context toneContext = dualToneContexts.get(tone);
                                if (refreshDualTone != null && toneContext != null) refreshDualTone.invoke(tone, toneContext);
                            } catch (ReflectiveOperationException error) {
                                module.log(Log.ERROR, "NothingAccentIcons", "Two-tone palette update failed", error);
                            }
                        }
                        Object[] targets;
                        synchronized (dispatchers) { targets = dispatchers.keySet().toArray(); }
                        for (Object target : targets) {
                            try { applyIntensity.invoke(target, intensity.getFloat(target)); }
                            catch (ReflectiveOperationException error) {
                                module.log(Log.ERROR, "NothingAccentIcons", "Status palette update failed", error);
                            }
                        }
                    };
                    context.registerComponentCallbacks(new ComponentCallbacks() {
                        @Override public void onConfigurationChanged(Configuration configuration) {
                            main.post(refresh);
                        }
                        @Override public void onLowMemory() { }
                    });
                    // Asset-path-only changes do not always invoke ComponentCallbacks on Nothing OS.
                    IntentFilter filter = new IntentFilter("android.intent.action.OVERLAY_CHANGED");
                    filter.addDataScheme("package");
                    filter.addDataSchemeSpecificPart("android", android.os.PatternMatcher.PATTERN_LITERAL);
                    context.registerReceiver(new BroadcastReceiver() {
                        @Override public void onReceive(Context ignored, Intent intent) { main.post(refresh); }
                    }, filter, Context.RECEIVER_NOT_EXPORTED);
                }
                report("icon dispatcher");
                return result;
            });
        }
    }

    private void hookDualTone(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> type = loader.loadClass("com.android.systemui.DualToneHandler");
        Class<?> color = loader.loadClass("com.android.systemui.DualToneHandler$Color");
        Field light = field(type, "lightColor"), dark = field(type, "darkColor");
        Field single = field(color, "single"), background = field(color, "background"), fill = field(color, "fill");
        Constructor<?> palette = color.getDeclaredConstructor(int.class, int.class, int.class);
        palette.setAccessible(true);
        refreshDualTone = type.getDeclaredMethod("setColorsFromContext", Context.class);
        for (Constructor<?> constructor : type.getDeclaredConstructors()) module.deoptimize(constructor);
        module.hook(refreshDualTone)
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    Context context = (Context) chain.getArg(0);
                    dualToneContexts.put(chain.getThisObject(), context.getApplicationContext());
                    for (Field endpoint : new Field[]{light, dark}) {
                        Object original = endpoint.get(chain.getThisObject());
                        endpoint.set(chain.getThisObject(), palette.newInstance(
                                foreground(context, single.getInt(original)),
                                foreground(context, background.getInt(original)),
                                foreground(context, fill.getInt(original))));
                    }
                    report("two-tone icons");
                    return result;
                });
    }

    private void hookIconSetters(ClassLoader loader) throws ReflectiveOperationException {
        if (TintSettings.enabled(ColorSettings.Group.STATUS)) {
        Class<?> manager = loader.loadClass("com.android.systemui.statusbar.phone.ui.TintedIconManager");
        Field context = field(manager.getSuperclass(), "mContext");
        module.hook(manager.getDeclaredMethod("setTint", int.class, int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain ->
                        chain.proceed(new Object[]{foreground((Context) context.get(chain.getThisObject()),
                                (int) chain.getArg(0)), chain.getArg(1)}));
        Class<?> icon = loader.loadClass("com.android.systemui.statusbar.StatusBarIconView");
        module.hook(icon.getDeclaredMethod("setStaticDrawableColor", int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain ->
                        chain.proceed(new Object[]{foreground(((View) chain.getThisObject()).getContext(),
                                 (int) chain.getArg(0))}));
        }
        if (!TintSettings.enabled(ColorSettings.Group.BATTERY)) return;
        Class<?> battery = loader.loadClass("com.android.systemui.battery.BatteryMeterView");
        module.hook(battery.getDeclaredMethod("updateColors", int.class, int.class, int.class))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    View meter = (View) chain.getThisObject();
                    Context ctx = meter.getContext();
                    Object result = chain.proceed(new Object[]{foreground(ctx, (int) chain.getArg(0), ColorSettings.Group.BATTERY),
                            foreground(ctx, (int) chain.getArg(1), ColorSettings.Group.BATTERY),
                            foreground(ctx, (int) chain.getArg(2), ColorSettings.Group.BATTERY)});
                    return result;
                });
    }

    private void hookCarrier(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> type = loader.loadClass("com.android.systemui.statusbar.phone.KeyguardStatusBarView");
        Class<?> manager = loader.loadClass("com.android.systemui.statusbar.phone.ui.TintedIconManager");
        Field label = field(type, "mCarrierLabel");
        module.hook(type.getDeclaredMethod("updateIconsAndTextColors", manager))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    if (label.get(chain.getThisObject()) instanceof TextView text) {
                        text.setTextColor(foreground(text.getContext(), text.getCurrentTextColor()));
                        report("lock-screen carrier");
                    }
                    return result;
                });
    }

    private void hookBattery(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> type = loader.loadClass("com.android.systemui.battery.unified.BatteryLayersDrawable");
        Class<?> palette = loader.loadClass("com.android.systemui.battery.unified.BatteryColors");
        Class<?> profile = loader.loadClass("com.android.systemui.battery.unified.ColorProfile");
        Field context = field(type, "context");
        Method[] getters = palette.getDeclaredMethods();
        module.hook(type.getDeclaredMethod("setColors", palette))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object original = chain.getArg(0);
                    if (original == null || Proxy.isProxyClass(original.getClass())) return chain.proceed();
                    return chain.proceed(new Object[]{themedPalette(loader,
                            (Context) context.get(chain.getThisObject()), original, palette, getters)});
                });
        Field[] text = {field(type, "textOnly"), field(type, "spaceSharingText"), field(type, "attribution")};
        // Stock low-battery glyphs are black; keep them legible on the new dark fill.
        module.hook(type.getDeclaredMethod("updateColorProfile", boolean.class, profile, palette))
                .setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                    // The status bar never calls setColors; here the drawable receives its palette,
                    // including the charging state colour that used to stay stock green.
                    Object original = chain.getArg(2);
                    Object result = original == null || Proxy.isProxyClass(original.getClass()) ? chain.proceed()
                            : chain.proceed(new Object[]{chain.getArg(0), chain.getArg(1),
                                    themedPalette(loader, (Context) context.get(chain.getThisObject()),
                                            original, palette, getters)});
                    if ("Error".equals(chain.getArg(1).toString())) {
                        Context ctx = (Context) context.get(chain.getThisObject());
                        int contrast = ctx.getColor(android.R.color.system_accent1_100);
                        int stockFill = ctx.getColor(android.R.color.system_accent1_700);
                        int customFill = TintSettings.adaptiveColor(ColorSettings.Group.BATTERY,
                                AccentColors.resolve(ctx, android.R.color.system_accent1_700),
                                android.R.color.system_accent1_700);
                        if (customFill != stockFill) {
                            contrast = android.graphics.Color.luminance(customFill) > 0.4f
                                    ? android.graphics.Color.BLACK : android.graphics.Color.WHITE;
                        }
                        for (Field field : text) ((Drawable) field.get(chain.getThisObject())).setTint(contrast);
                    }
                    return result;
                });
        for (Method method : type.getDeclaredMethods()) {
            if (Set.of("setColors", "setColorsSpecific", "handleUpdateState").contains(method.getName())) {
                module.deoptimize(method);
            }
        }
    }

    /** Only palette getters are replaced; SystemUI still chooses Active/Warning/Error/None. */
    private Object themedPalette(ClassLoader loader, Context ctx, Object original, Class<?> palette, Method[] getters) {
        int light = TintSettings.adaptiveColor(ColorSettings.Group.BATTERY,
                AccentColors.resolve(ctx, android.R.color.system_accent1_100), android.R.color.system_accent1_100);
        int dark = TintSettings.adaptiveColor(ColorSettings.Group.BATTERY,
                AccentColors.resolve(ctx, android.R.color.system_accent1_700), android.R.color.system_accent1_700);
        Map<String, Integer> colors = new HashMap<>();
        for (Method getter : getters) {
            if (getter.getReturnType() != int.class || getter.getParameterCount() != 0) continue;
            try {
                int color = (int) getter.invoke(original);
                int shade = StatusBarColors.shade(getter.getName(), color);
                colors.put(getter.getName(), shade == 0 ? color
                        : WidgetTint.apply(color, shade == 100 ? light : dark));
            } catch (ReflectiveOperationException ignored) {
                // An unreadable getter keeps its stock colour.
            }
        }
        Object themed = Proxy.newProxyInstance(loader, new Class<?>[]{palette}, (proxy, method, args) -> {
            if (method.getName().equals("equals")) return proxy == args[0];
            if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
            Integer color = colors.get(method.getName());
            return color != null ? color : method.invoke(original, args);
        });
        report("battery palette (yellow unchanged)");
        return themed;
    }

    private static int foreground(Context context, int original) {
        return foreground(context, original, ColorSettings.Group.STATUS);
    }

    private static int foreground(Context context, int original, ColorSettings.Group group) {
        int shade = StatusBarColors.foregroundShade(original);
        if (shade == 0) return original;
        int resource = shade == 100 ? android.R.color.system_accent1_100 : android.R.color.system_accent1_700;
        return WidgetTint.apply(original,
                TintSettings.adaptiveColor(group, AccentColors.resolve(context, resource), resource));
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private void report(String name) {
        if (reported.add(name)) module.log(Log.INFO, "NothingAccentIcons", "Status bar accent applied: " + name);
    }
}
