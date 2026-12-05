package dev.astra.nothingaccenticons;

import java.util.ArrayList;
import java.util.List;

/** Immutable input shared by drafts and saved samples, not a generated system palette. */
record PaletteSource(List<Integer> colors) {
    PaletteSource {
        colors = List.copyOf(colors);
        if (colors.size() != 1 && colors.size() != 3) {
            throw new IllegalArgumentException("Нужен один цвет или три акцента");
        }
        for (int color : colors) {
            if ((color >>> 24) != 255) throw new IllegalArgumentException("Источник палитры должен быть непрозрачным");
        }
    }

    boolean isTriple() { return colors.size() == 3; }

    PaletteSource withColor(int index, int color) {
        List<Integer> edited = new ArrayList<>(colors);
        edited.set(index, color);
        return new PaletteSource(edited);
    }
}
