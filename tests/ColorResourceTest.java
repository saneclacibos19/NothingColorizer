package dev.astra.nothingaccenticons;

public final class ColorResourceTest {
    public static void main(String[] args) {
        String target = "com.nothing.launcher:color/mono_nothing_foreground_color";
        check(ForegroundTint.isTargetResource(target), "Recolor Nothing's monochrome foreground");
        check(ForegroundTint.isFolderCoverPalette("com.nothing.launcher:color/nt_custom_image_color"),
                "Recolor built-in cover choices, including the selected state");
        for (String untouched : new String[]{null, "", target,
                "other.pack:color/nt_custom_image_color", "com.nothing.launcher:drawable/nt_custom_image_color",
                "com.nothing.launcher:color/nt_folder_style_color", "com.nothing.launcher:color/folder_cover_item_bg_color"}) {
            check(!ForegroundTint.isFolderCoverPalette(untouched), "Keep backgrounds and emoji palette: " + untouched);
        }
        for (String cover : new String[]{"smile", "game", "shopping", "social", "cherry", "work", "media",
                "music", "finance", "tools", "travel", "productivity", "reading", "workout", "bomb",
                "favourites", "cat", "pearlMilkTea", "helicopter"}) {
            check(ForegroundTint.isBuiltinFolderCover("custom:" + cover), "Recolor stock cover: " + cover);
        }
        for (String untouched : new String[]{null, "", "custom:emoji", "emoji:😀", "image:photo",
                "custom:unknown", "custom:tools:photo", "tools"}) {
            check(!ForegroundTint.isBuiltinFolderCover(untouched), "Keep user content: " + untouched);
        }
        check(ForegroundTint.isFolderCoverText("Travel:🌐", true), "Accent the folder's emoji glyph");
        check(ForegroundTint.isFolderCoverText("🌐", true), "Support legacy emoji values without a category");
        for (String value : new String[]{null, "", "custom:emoji", "custom:tools", "custom:unknown"}) {
            check(!ForegroundTint.isFolderCoverText(value, true), "Do not treat built-in symbols as text");
        }
        check(!ForegroundTint.isFolderCoverText("image:photo", false), "Do not tint image-only content");
        for (String untouched : new String[]{null, "", "com.nothing.launcher:color/mono_nothing_background_color",
                "com.nothing.launcher:color/mono_color_foreground_color",
                "com.nothing.launcher:color/nt_all_apps_label_color",
                "android:color/mono_nothing_foreground_color",
                "other.pack:color/mono_nothing_foreground_color"}) {
            check(!ForegroundTint.isTargetResource(untouched), "Do not recolor: " + untouched);
        }
        for (String suffix : new String[]{"light", "dark"}) {
            check(ForegroundTint.isNavigationHandleResource(
                    "com.nothing.launcher:color/taskbar_stashed_handle_" + suffix + "_color"),
                    "Recolor the gesture handle's " + suffix + " resource");
        }
        for (String untouched : new String[]{null, "", target,
                "com.nothing.launcher:color/taskbar_background_color",
                "other.pack:color/taskbar_stashed_handle_light_color",
                "com.nothing.launcher:drawable/taskbar_stashed_handle_light_color"}) {
            check(!ForegroundTint.isNavigationHandleResource(untouched), "Keep unrelated resource: " + untouched);
        }
        System.out.println("ColorResource: all checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
