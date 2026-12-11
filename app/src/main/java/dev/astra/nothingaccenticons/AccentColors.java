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

    /** Resolved resource ids; the colour itself is read on every call so a theme change shows. */
    private static final java.util.Map<Long, Integer> ROLE_IDS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The element colour of a theme role for a requested accent tone.
     *
     * A palette may give one tone to every family: the themed Tokyo Night build used on the test
     * phone resolves both 100 and 700 of accent1/accent2/accent3/neutral1/neutral2 to the same
     * foreground and background, so the family would never show. Then the role falls back to its
     * 200 tone, the one the app previews. Resource ids are looked up by name because the ROM
     * build shifts the compiled accent2/accent3/neutral2 ids away from the SDK constants.
     */
    static int role(Resources resources, int shade, ColorSettings.ThemeRole role) {
        if (role == null) return 0;
        long key = ((long) shade << 3) | role.ordinal();
        Integer cached = ROLE_IDS.get(key);
        int id;
        if (cached != null) {
            id = cached;
        } else {
            id = resolveRoleId(resources, shade, role);
            ROLE_IDS.put(key, id);
        }
        return id == 0 ? 0 : resources.getColor(id, null);
    }

    private static int resolveRoleId(Resources resources, int shade, ColorSettings.ThemeRole role) {
        String accent = "android:color/system_accent1_";
        String name;
        try { name = resources.getResourceName(shade); }
        catch (Resources.NotFoundException error) { return 0; }
        if (!name.startsWith(accent)) return 0;
        String family = switch (role) {
            case PRIMARY -> "system_accent1_";
            case SECONDARY -> "system_accent2_";
            case TERTIARY -> "system_accent3_";
            case NEUTRAL1 -> "system_neutral1_";
            case NEUTRAL2 -> "system_neutral2_";
        };
        String tone = name.substring(accent.length());
        int own = colorId(resources, family + tone), base = colorId(resources, accent + tone);
        if (own != 0 && base != 0 && resources.getColor(own, null) != resources.getColor(base, null)) {
            return own;
        }
        return colorId(resources, family + "200");
    }

    private static int colorId(Resources resources, String entry) {
        return resources.getIdentifier(entry, "color", "android");
    }

    static int role(Context context, int shade, ColorSettings.ThemeRole role) {
        return role(context.getResources(), shade, role);
    }
}
