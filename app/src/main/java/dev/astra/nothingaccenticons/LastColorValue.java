package dev.astra.nothingaccenticons;

import java.util.function.IntFunction;

/** One replacement value per owner; a palette change replaces it rather than growing a history. */
final class LastColorValue<T> {
    private final IntFunction<T> factory;
    private int color;
    private T value;

    LastColorValue(IntFunction<T> factory) { this.factory = factory; }

    synchronized T get(int requestedColor) {
        if (value == null || color != requestedColor) {
            T replacement = factory.apply(requestedColor);
            color = requestedColor;
            value = replacement;
        }
        return value;
    }
}
