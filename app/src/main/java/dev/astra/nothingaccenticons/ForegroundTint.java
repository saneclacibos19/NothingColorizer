package dev.astra.nothingaccenticons;

final class ForegroundTint {
    private static final java.util.Set<String> FOLDER_COVERS = java.util.Set.of(
            "custom:smile", "custom:game", "custom:shopping", "custom:social", "custom:cherry",
            "custom:work", "custom:media", "custom:music", "custom:finance", "custom:tools",
            "custom:travel", "custom:productivity", "custom:reading", "custom:workout", "custom:bomb",
            "custom:favourites", "custom:cat", "custom:pearlMilkTea", "custom:helicopter");

    static boolean isBuiltinFolderCover(String value) {
        return value != null && FOLDER_COVERS.contains(value);
    }

    static boolean isFolderCoverText(String value, boolean hasText) {
        return hasText && value != null && !value.isEmpty() && !value.startsWith("custom");
    }

    static boolean isFolderCoverPalette(String name) {
        return "com.nothing.launcher:color/nt_custom_image_color".equals(name);
    }

    static boolean isNavigationHandleResource(String name) {
        return "com.nothing.launcher:color/taskbar_stashed_handle_light_color".equals(name)
                || "com.nothing.launcher:color/taskbar_stashed_handle_dark_color".equals(name);
    }

    /** The launcher draws icon dots from the tertiary system tone, so it is tinted by name. */
    static boolean isNotificationDot(String name) {
        return "com.nothing.launcher:color/shortcut_dot_color".equals(name)
                || "com.nothing.launcher:color/notification_dot_color_dark".equals(name)
                || "com.nothing.launcher:color/notification_dot_color_light".equals(name);
    }

    static boolean isTargetResource(String name) {
        return "com.nothing.launcher:color/mono_nothing_foreground_color".equals(name);
    }

    static int apply(String resourceName, int original, int accent) {
        return isTargetResource(resourceName) ? accent : original;
    }
}
