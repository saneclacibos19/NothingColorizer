package dev.astra.nothingaccenticons;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.LightingColorFilter;
import android.graphics.ColorFilter;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuff;
import android.graphics.Matrix;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.Rect;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.AnimationDrawable;
import android.graphics.drawable.Drawable;
import android.content.res.Resources;
import android.content.res.ColorStateList;
import android.util.Log;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.AnalogClock;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.WeakHashMap;
import java.util.Collections;

/** Handles widget colors supplied as literal values rather than named resources. */
final class WidgetViews {
    private final XposedModule module;
    private final Map<Class<?>, List<Field>> fields = new HashMap<>();
    private final Map<Drawable, Integer> drawables = new WeakHashMap<>();
    private final Set<String> reportedText = new HashSet<>();
    private final Set<Method> hookedDraws = new HashSet<>();
    private final Map<ImageView, ColorStateList> imageColors = new WeakHashMap<>();
    private final Map<AnalogClock, ColorStateList[]> clockColors = new WeakHashMap<>();
    private final Map<AnalogClock, Boolean> lightDials = new WeakHashMap<>();
    private final Map<Bitmap, Boolean> bitmapGlyphs = new WeakHashMap<>();
    private final Set<ClassLoader> lottieLoaders = new HashSet<>();
    private final Map<Drawable, Boolean> lottieReady = new WeakHashMap<>();
    private record FilterTint(int color, PorterDuff.Mode mode) { }
    private final Map<ColorFilter, FilterTint> filterColors = Collections.synchronizedMap(new WeakHashMap<>());
    private final ThreadLocal<View> drawingText = new ThreadLocal<>();
    private boolean reportedError;

    private WidgetViews(XposedModule module) { this.module = module; }

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        WidgetViews tint = new WidgetViews(module);
        Class<?> host = loader.loadClass("com.nothing.cardhost.CardWidgetHostView");
        module.hook(host.getDeclaredMethod("onLayout", boolean.class, int.class, int.class, int.class, int.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    tint.inspectTree((View) chain.getThisObject());
                    return result;
                });
        tint.hookDraw(ImageView.class.getDeclaredMethod("onDraw", Canvas.class));
        tint.hookDraw(AnalogClock.class.getDeclaredMethod("onDraw", Canvas.class));
        module.hook(Paint.class.getDeclaredMethod("setColor", int.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    View view = tint.drawingText.get();
                    int original = (int) chain.getArg(0);
                    if (view == null || !WidgetTint.isLightNeutral(original)) return chain.proceed();
                    int accent = view.getContext().getColor(android.R.color.system_accent1_100);
                    Object result = chain.proceed(new Object[]{WidgetTint.apply(original, accent)});
                    if (tint.reportedText.add(view.getClass().getName())) {
                        module.log(Log.INFO, "NothingAccentIcons", "Widget paint applied: " + view.getClass().getName());
                    }
                    if (view instanceof ImageView) tint.reportGraphic(viewName(view), "paint");
                    return result;
                });
        module.hook(PorterDuffColorFilter.class.getDeclaredConstructor(int.class, PorterDuff.Mode.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object result = chain.proceed();
                    int color = (int) chain.getArg(0);
                    if (WidgetTint.isLightNeutral(color)) tint.filterColors.put((ColorFilter) chain.getThisObject(),
                            new FilterTint(color, (PorterDuff.Mode) chain.getArg(1)));
                    return result;
                });
        module.hook(Paint.class.getDeclaredMethod("setColorFilter", ColorFilter.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    View view = tint.drawingText.get();
                    if (view == null) return chain.proceed();
                    FilterTint color = tint.filterColors.get((ColorFilter) chain.getArg(0));
                    if (color == null) return chain.proceed();
                    int accent = view.getContext().getColor(android.R.color.system_accent1_100);
                    Object result = chain.proceed(new Object[]{new PorterDuffColorFilter(
                            WidgetTint.apply(color.color(), accent), color.mode())});
                    tint.reportGraphic(viewName(view), "paint color filter");
                    return result;
                });
        module.hook(TextView.class.getDeclaredMethod("onDraw", Canvas.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    TextView view = (TextView) chain.getThisObject();
                    int original = view.getCurrentTextColor();
                    if (!isWidget(view) || !WidgetTint.isLightNeutral(original)) {
                        return chain.proceed();
                    }
                    View previous = tint.drawingText.get();
                    tint.drawingText.set(view);
                    try {
                        return chain.proceed();
                    } finally {
                        // Never change the TextView's state list or request another frame.
                        if (previous == null) tint.drawingText.remove();
                        else tint.drawingText.set(previous);
                    }
                });
        module.hook(View.class.getDeclaredMethod("onAttachedToWindow"))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    View view = (View) chain.getThisObject();
                    if (isWidget(view)) {
                        try {
                            for (Class<?> type = view.getClass(); type != null
                                    && type.getName().startsWith("com.nothing."); type = type.getSuperclass()) {
                                try { tint.hookDraw(type.getDeclaredMethod("onDraw", Canvas.class)); }
                                catch (NoSuchMethodException ignored) { }
                            }
                        } catch (RuntimeException | LinkageError error) {
                            if (!tint.reportedError) {
                                tint.reportedError = true;
                                module.log(Log.ERROR, "NothingAccentIcons", "Widget view tint skipped", error);
                            }
                        }
                    }
                    return chain.proceed();
                });
    }

    private void hookLottieImages(ClassLoader loader) throws ReflectiveOperationException {
        if (!lottieLoaders.add(loader)) return;
        // Widget APKs have their own copy of Lottie, separate from the launcher's.
        for (String name : new String[]{"FillContent", "StrokeContent", "BaseStrokeContent"}) {
            for (Method method : loader.loadClass("com.airbnb.lottie.animation.content." + name).getDeclaredMethods()) {
                if (method.getName().equals("draw")) module.deoptimize(method);
            }
        }
        Class<?> type = loader.loadClass("com.airbnb.lottie.model.layer.ImageLayer");
        Method bitmapMethod = type.getDeclaredMethod("getBitmap");
        bitmapMethod.setAccessible(true);
        Field paintField = type.getDeclaredField("paint");
        paintField.setAccessible(true);
        Field animationField = type.getDeclaredField("colorFilterAnimation");
        animationField.setAccessible(true);
        module.hook(type.getDeclaredMethod("drawLayer", Canvas.class, Matrix.class, int.class))
                .setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    View view = drawingText.get();
                    if (view == null || animationField.get(chain.getThisObject()) != null) return chain.proceed();
                    Bitmap bitmap = (Bitmap) bitmapMethod.invoke(chain.getThisObject());
                    if (bitmap == null || bitmap.isRecycled()) return chain.proceed();
                    boolean glyph = bitmapGlyphs.computeIfAbsent(bitmap,
                            key -> isWhiteGlyph(new BitmapDrawable(view.getResources(), key)));
                    if (!glyph) return chain.proceed();
                    Paint paint = (Paint) paintField.get(chain.getThisObject());
                    ColorFilter original = paint.getColorFilter();
                    if (original != null) return chain.proceed();
                    int accent = view.getContext().getColor(android.R.color.system_accent1_100);
                    paint.setColorFilter(new LightingColorFilter(accent, 0));
                    try {
                        Object result = chain.proceed();
                        reportGraphic(viewName(view), "lottie bitmap");
                        return result;
                    } finally { paint.setColorFilter(original); }
                });
    }

    private void inspectTree(View view) {
        String name = viewName(view);
        if (isWidget(view) && (name.equals("n_dot_human") || name.equals("human_view"))) {
            int accent = view.getContext().getColor(android.R.color.system_accent1_100);
            if (tintDrawable(view.getBackground(), accent)) reportGraphic(name, "animation frames");
        }
        if (isWidget(view)) {
            for (Class<?> type = view.getClass(); type != null && type.getName().startsWith("com.nothing.");
                    type = type.getSuperclass()) {
                try { hookDraw(type.getDeclaredMethod("onDraw", Canvas.class)); }
                catch (NoSuchMethodException ignored) { }
            }
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) inspectTree(group.getChildAt(i));
        }
    }

    private void hookDraw(Method method) {
        if (!hookedDraws.add(method)) return;
        module.deoptimize(method);
        if (method.getDeclaringClass().getName().equals("com.nothing.hearthstone.news.views.LinesView")) {
            hookNewsLines(method.getDeclaringClass());
        }
        module.hook(method).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
            View view = (View) chain.getThisObject();
            if (!isWidget(view)) return chain.proceed();
            if (view instanceof ImageView && !WidgetTint.isForegroundField(viewName(view))) return chain.proceed();
            try { apply(view); }
            catch (ReflectiveOperationException | RuntimeException error) {
                if (!reportedError) {
                    reportedError = true;
                    module.log(Log.ERROR, "NothingAccentIcons", "Widget view tint skipped", error);
                }
            }
            View previous = drawingText.get();
            // Only onDraw: backgrounds and child views are outside this scope.
            drawingText.set(view);
            try { return chain.proceed(); }
            finally {
                if (previous == null) drawingText.remove();
                else drawingText.set(previous);
            }
        });
    }

    private void hookNewsLines(Class<?> type) {
        for (Method method : type.getDeclaredMethods()) {
            if (!method.getName().equals("drawLine") || method.getParameterCount() != 2) continue;
            Field field;
            try {
                // LineData's paint field is fixed; resolve it once, not for every line and frame.
                field = method.getParameterTypes()[1].getDeclaredField("paint");
                field.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException error) {
                module.log(Log.ERROR, "NothingAccentIcons", "Widget view tint skipped", error);
                continue;
            }
            module.hook(method).setExceptionMode(XposedModule.ExceptionMode.PROTECTIVE).intercept(chain -> {
                View view = drawingText.get();
                if (view == null) return chain.proceed();
                Object data = chain.getArg(1);
                Paint paint = (Paint) field.get(data);
                if (paint == null || !WidgetTint.isLightNeutral(paint.getColor())) return chain.proceed();
                int original = paint.getColor();
                int accent = view.getContext().getColor(android.R.color.system_accent1_100);
                paint.setColor(WidgetTint.apply(original, accent));
                try {
                    Object result = chain.proceed();
                    reportGraphic(viewName(view), "cached line paint");
                    return result;
                } finally {
                    drawingText.remove();
                    try { paint.setColor(original); }
                    finally { drawingText.set(view); }
                }
            });
        }
    }

    private static boolean hasLightMarks(AnalogClock clock) {
        try {
            Field field = AnalogClock.class.getDeclaredField("mDial");
            field.setAccessible(true);
            Drawable dial = (Drawable) field.get(clock);
            return dial != null && isWhiteGlyph(dial, 96); // Thin marks need a larger sample.
        } catch (ReflectiveOperationException | RuntimeException error) {
            return false;
        }
    }

    private static boolean isPhotoWidget(View view) {
        for (ViewParent parent = view.getParent(); parent instanceof View ancestor; parent = ancestor.getParent()) {
            if ("pt_container".equals(viewName(ancestor))) return true;
        }
        return false;
    }

    private static boolean isWidget(View view) {
        for (View current = view; current != null;) {
            if (WidgetTint.isWidgetPackage(current.getContext().getPackageName())) return true;
            ViewParent parent = current.getParent();
            current = parent instanceof View next ? next : null;
        }
        return false;
    }

    private static String viewName(View view) {
        try { return view.getResources().getResourceEntryName(view.getId()); }
        catch (Resources.NotFoundException ignored) { return view.getClass().getSimpleName(); }
    }

    private void reportGraphic(String name, String detail) {
        if (reportedText.add("graphic:" + name)) {
            module.log(Log.INFO, "NothingAccentIcons", "Widget graphic applied: " + name + "; " + detail);
        }
    }

    private void apply(View view) throws ReflectiveOperationException {
        if (view.getClass().getName().equals("com.airbnb.lottie.LottieAnimationView")) {
            hookLottieImages(view.getClass().getClassLoader());
            ImageView image = (ImageView) view;
            if (image.getDrawable() != null && lottieReady.put(image.getDrawable(), true) == null) {
                // Rebuild software frames that may have been cached before hooks were installed.
                image.getDrawable().invalidateSelf();
            }
        }
        if (view instanceof AnalogClock clock) {
            int accent = view.getContext().getColor(android.R.color.system_accent1_100);
            ColorStateList[] original = clockColors.computeIfAbsent(clock,
                    key -> new ColorStateList[]{key.getHourHandTintList(), key.getMinuteHandTintList(), key.getDialTintList()});
            if (original[0] == null || !original[0].isStateful() && WidgetTint.isLightNeutral(original[0].getDefaultColor())) {
                if (clock.getHourHandTintList() == null || clock.getHourHandTintList().getDefaultColor() != accent) {
                    clock.setHourHandTintList(ColorStateList.valueOf(accent));
                    reportGraphic("clock_hour", "hand tint");
                }
            }
            if (original[1] == null || !original[1].isStateful() && WidgetTint.isNeutralGlyph(new int[]{original[1].getDefaultColor()})) {
                int minute = WidgetTint.shade(original[1] == null ? 0xff999999 : original[1].getDefaultColor(), accent);
                if (clock.getMinuteHandTintList() == null || clock.getMinuteHandTintList().getDefaultColor() != minute) {
                    clock.setMinuteHandTintList(ColorStateList.valueOf(minute));
                    reportGraphic("clock_minute", "hand tint");
                }
            }
            // Only dials made of light marks on transparency; a dial that carries the dark face stays as is.
            if (original[2] == null && clock.getDialTintList() == null
                    && lightDials.computeIfAbsent(clock, WidgetViews::hasLightMarks)) {
                clock.setDialTintList(ColorStateList.valueOf(accent));
                reportGraphic("clock_dial", "dial tint");
            }
        }
        List<Field> foreground = fields.computeIfAbsent(view.getClass(), WidgetViews::foregroundFields);
        if (!(view instanceof ImageView) && foreground.isEmpty()) return;
        int accent = view.getContext().getColor(android.R.color.system_accent1_100);
        if (view instanceof ImageView image) {
            String name = viewName(view);
            if (WidgetTint.isForegroundField(name)) {
                ColorStateList colors = image.getImageTintList();
                if (colors != null && !colors.isStateful() && WidgetTint.isLightNeutral(colors.getDefaultColor())) {
                    imageColors.put(image, colors);
                }
                ColorStateList original = imageColors.get(image);
                if (original != null && colors != null && !colors.isStateful()) {
                    int color = WidgetTint.apply(original.getDefaultColor(), accent);
                    if (colors.getDefaultColor() != color) {
                        image.setImageTintList(ColorStateList.valueOf(color));
                        reportGraphic(name, "image tint");
                    }
                } else if (colors == null && (WidgetTint.photoWidgetTint || !isPhotoWidget(image))
                        && tintDrawable(image.getDrawable(), accent)) {
                    reportGraphic(name, "drawable");
                }
            }
        }
        for (Field field : foreground) {
            Object value = field.get(view);
            if (value instanceof Paint paint && WidgetTint.isLightNeutral(paint.getColor())) {
                paint.setColor(WidgetTint.apply(paint.getColor(), accent));
            } else if (value instanceof Drawable drawable) {
                if (tintDrawable(drawable, accent)) reportGraphic(field.getName(), "drawable");
            }
        }
    }

    private static List<Field> foregroundFields(Class<?> type) {
        List<Field> result = new ArrayList<>();
        for (Class<?> current = type; current != null && current.getName().startsWith("com.nothing.");
                current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && WidgetTint.isForegroundField(field.getName())
                        && (Paint.class.isAssignableFrom(field.getType()) || Drawable.class.isAssignableFrom(field.getType()))) {
                    field.setAccessible(true);
                    result.add(field);
                }
            }
        }
        return result;
    }

    private boolean tintDrawable(Drawable drawable, int accent) {
        if (drawable instanceof AnimationDrawable animation) {
            boolean changed = false;
            for (int i = 0; i < animation.getNumberOfFrames(); i++) {
                changed |= tintDrawable(animation.getFrame(i), accent);
            }
            return changed;
        }
        if (drawable == null || drawable.isStateful() || drawable instanceof Animatable) return false;
        Integer previous = drawables.get(drawable);
        if (previous != null && (previous == 0 || previous == accent)) return false;
        if (previous == null && !isWhiteGlyph(drawable)) {
            drawables.put(drawable, 0);
            return false;
        }
        // Multiplication keeps dark cutouts and grey shading, unlike SRC_IN tint.
        drawable.mutate().setColorFilter(new LightingColorFilter(accent, 0));
        drawables.put(drawable, accent);
        return true;
    }

    private static boolean isWhiteGlyph(Drawable drawable) {
        return isWhiteGlyph(drawable, 24);
    }

    private static boolean isWhiteGlyph(Drawable drawable, int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Rect bounds = new Rect(drawable.getBounds());
        try {
            drawable.setBounds(0, 0, size, size);
            drawable.draw(new Canvas(bitmap));
            int[] pixels = new int[size * size];
            bitmap.getPixels(pixels, 0, size, 0, 0, size, size);
            return WidgetTint.isNeutralGlyph(pixels);
        } catch (RuntimeException error) {
            return false; // Hardware-only pictures and unsupported drawables stay untouched.
        } finally {
            drawable.setBounds(bounds);
            bitmap.recycle();
        }
    }
}
