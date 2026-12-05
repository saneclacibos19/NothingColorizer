package dev.astra.nothingaccenticons;

import android.appwidget.AppWidgetHostView;
import android.content.ComponentName;
import android.view.View;
import android.view.ViewParent;
import java.lang.reflect.Method;
import java.util.WeakHashMap;

/** Owner discovery at layout/attachment; weak per-view enum values on the drawing path. */
final class WidgetScope {
    private final Class<?> host;
    private final Method info;
    private final Method provider;
    private final WeakHashMap<View, WidgetKinds.Kind> kinds = new WeakHashMap<>();

    WidgetScope(ClassLoader loader) throws ReflectiveOperationException {
        host = loader.loadClass("com.nothing.cardhost.CardWidgetHostView");
        info = host.getDeclaredMethod("getAppWidgetInfo");
        Method candidate = null;
        for (Method method : info.getReturnType().getDeclaredMethods()) {
            if (method.getReturnType() == ComponentName.class && method.getParameterCount() == 0) {
                if (candidate != null) throw new NoSuchMethodException("Ambiguous widget provider metadata");
                candidate = method;
            }
        }
        if (candidate == null) throw new NoSuchMethodException("Widget provider metadata missing");
        candidate.setAccessible(true);
        provider = candidate;
    }

    WidgetKinds.Kind kind(View view) {
        WidgetKinds.Kind cached = kinds.get(view);
        if (cached != null) return cached;
        WidgetKinds.Kind result = discover(view);
        if (result != null) kinds.put(view, result);
        return result;
    }

    boolean enabled(View view) { return TintSettings.widgetEnabled(kind(view)); }
    void attached(View view) { kinds.remove(view); }
    void remember(View view, WidgetKinds.Kind kind) {
        if (kind == null) kinds.remove(view);
        else kinds.put(view, kind);
    }

    WidgetKinds.Kind discover(View view) {
        WidgetKinds.Kind fallback = null;
        for (View current = view; current != null;) {
            if (host.isInstance(current)) {
                try {
                    Object metadata = info.invoke(current);
                    ComponentName component = metadata == null ? null : (ComponentName) provider.invoke(metadata);
                    if (component != null) return WidgetKinds.provider(component.getPackageName(), component.getClassName());
                } catch (ReflectiveOperationException ignored) {
                    // Unknown metadata must not classify one known widget as a different known type.
                }
            } else if (current instanceof AppWidgetHostView standard && standard.getAppWidgetInfo() != null) {
                ComponentName component = standard.getAppWidgetInfo().provider;
                if (component != null) return WidgetKinds.provider(component.getPackageName(), component.getClassName());
            }
            if (fallback == null) fallback = WidgetKinds.provider(current.getContext().getPackageName(), current.getClass().getName());
            ViewParent parent = current.getParent();
            current = parent instanceof View next ? next : null;
        }
        return fallback;
    }
}
