package dev.astra.nothingaccenticons;

import android.content.Context;
import android.content.res.Resources;

/** Iconify BASIC publishes its primary color to two public framework aliases. */
final class AccentColors {
    private AccentColors() { }

    // The stock aliases are different. Iconify replaces both with the same opaque color.
    // Read through the caller's Resources so Android handles overlay refresh and user scope.
    static int basic(Resources resources, Resources.Theme theme) {
        int blue = resources.getColor(android.R.color.holo_blue_light, theme);
        return blue == resources.getColor(android.R.color.holo_green_light, theme) ? blue : 0;
    }

    static int resolve(Context context, int shade) {
        return resolve(context.getResources(), shade, context.getTheme());
    }

    static int resolve(Resources resources, int shade, Resources.Theme theme) {
        int basic = basic(resources, theme);
        return basic != 0 ? basic : resources.getColor(shade, theme);
    }
}
