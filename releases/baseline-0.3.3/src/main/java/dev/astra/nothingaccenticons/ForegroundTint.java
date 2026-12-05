package dev.astra.nothingaccenticons;

final class ForegroundTint {
    static boolean isNavigationHandleResource(String name) {
        return "com.nothing.launcher:color/taskbar_stashed_handle_light_color".equals(name)
                || "com.nothing.launcher:color/taskbar_stashed_handle_dark_color".equals(name);
    }

    static boolean isTargetResource(String name) {
        return "com.nothing.launcher:color/mono_nothing_foreground_color".equals(name);
    }

    static int apply(String resourceName, int original, int accent) {
        return isTargetResource(resourceName) ? accent : original;
    }
}
