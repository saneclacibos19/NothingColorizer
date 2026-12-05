package dev.astra.nothingaccenticons;

import java.lang.reflect.Method;
import java.util.Optional;

/** Class definitions do not change on later layouts; new class loaders have distinct Class keys. */
final class DrawMethodLookup {
    private final ClassValue<Optional<Method>> methods;

    DrawMethodLookup(Class<?> canvasType) {
        methods = new ClassValue<>() {
            @Override
            protected Optional<Method> computeValue(Class<?> type) {
                try { return Optional.of(type.getDeclaredMethod("onDraw", canvasType)); }
                catch (NoSuchMethodException ignored) { return Optional.empty(); }
            }
        };
    }

    Method find(Class<?> type) { return methods.get(type).orElse(null); }
}
