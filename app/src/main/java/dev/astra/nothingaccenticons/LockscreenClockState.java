package dev.astra.nothingaccenticons;

import java.lang.reflect.Field;

/** Native clock state is private/protected, not a public Java getter contract. */
final class LockscreenClockState {
    private final Field doze, off, dark;
    LockscreenClockState(Class<?> base) throws NoSuchFieldException {
        doze = field(base, "isDoze"); off = field(base, "isScreenOff"); dark = field(base, "isRegionDark");
    }
    boolean inactive(Object view) throws IllegalAccessException { return doze.getBoolean(view) || off.getBoolean(view); }
    boolean darkText(Object view) throws IllegalAccessException { return Boolean.FALSE.equals(dark.get(view)); }
    private static Field field(Class<?> base, String name) throws NoSuchFieldException {
        Field field = base.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
