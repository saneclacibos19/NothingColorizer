package dev.astra.nothingaccenticons;

import java.util.Map;
import java.util.Objects;

/** Resolved opaque base colors. Native Monet supplies values; this model never invents tones. */
record PaletteRoles(Map<Role, Integer> light, Map<Role, Integer> dark) {
    enum Role {
        PRIMARY, ON_PRIMARY, PRIMARY_CONTAINER, ON_PRIMARY_CONTAINER,
        SECONDARY, ON_SECONDARY, SECONDARY_CONTAINER, ON_SECONDARY_CONTAINER,
        TERTIARY, ON_TERTIARY, TERTIARY_CONTAINER, ON_TERTIARY_CONTAINER,
        SURFACE, ON_SURFACE, SURFACE_VARIANT, ON_SURFACE_VARIANT,
        OUTLINE, ERROR, ON_ERROR, ERROR_CONTAINER, ON_ERROR_CONTAINER
    }

    PaletteRoles {
        light = snapshot(light);
        dark = snapshot(dark);
    }

    int color(Role role, boolean night) { return (night ? dark : light).get(Objects.requireNonNull(role)); }

    private static Map<Role, Integer> snapshot(Map<Role, Integer> values) {
        Map<Role, Integer> result = Map.copyOf(values);
        if (result.size() != Role.values().length) throw new IllegalArgumentException("Неполная палитра ролей");
        for (int color : result.values()) {
            if ((color >>> 24) != 255) throw new IllegalArgumentException("Базовые роли должны быть непрозрачными");
        }
        return result;
    }
}
