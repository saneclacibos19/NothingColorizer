package dev.astra.nothingaccenticons;

final class ForegroundTint {
    static boolean isTargetResource(String name) {
        return "com.nothing.launcher:color/mono_nothing_foreground_color".equals(name);
    }

    static int apply(String resourceName, int original, int accent) {
        return isTargetResource(resourceName) ? accent : original;
    }
}
