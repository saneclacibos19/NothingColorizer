package dev.astra.nothingaccenticons;

import android.content.Context;
import android.provider.Settings;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Compares the read-only firmware generator with the palette actually applied by SystemUI. */
final class PaletteGeneratorDeviceTest {
    private static final Map<PaletteRoles.Role, int[]> RESOURCES = new EnumMap<>(PaletteRoles.Role.class);
    static {
        RESOURCES.put(PaletteRoles.Role.PRIMARY, new int[]{android.R.color.system_primary_light, android.R.color.system_primary_dark});
        RESOURCES.put(PaletteRoles.Role.ON_PRIMARY, new int[]{android.R.color.system_on_primary_light, android.R.color.system_on_primary_dark});
        RESOURCES.put(PaletteRoles.Role.PRIMARY_CONTAINER, new int[]{android.R.color.system_primary_container_light, android.R.color.system_primary_container_dark});
        RESOURCES.put(PaletteRoles.Role.ON_PRIMARY_CONTAINER, new int[]{android.R.color.system_on_primary_container_light, android.R.color.system_on_primary_container_dark});
        RESOURCES.put(PaletteRoles.Role.SECONDARY, new int[]{android.R.color.system_secondary_light, android.R.color.system_secondary_dark});
        RESOURCES.put(PaletteRoles.Role.ON_SECONDARY, new int[]{android.R.color.system_on_secondary_light, android.R.color.system_on_secondary_dark});
        RESOURCES.put(PaletteRoles.Role.SECONDARY_CONTAINER, new int[]{android.R.color.system_secondary_container_light, android.R.color.system_secondary_container_dark});
        RESOURCES.put(PaletteRoles.Role.ON_SECONDARY_CONTAINER, new int[]{android.R.color.system_on_secondary_container_light, android.R.color.system_on_secondary_container_dark});
        RESOURCES.put(PaletteRoles.Role.TERTIARY, new int[]{android.R.color.system_tertiary_light, android.R.color.system_tertiary_dark});
        RESOURCES.put(PaletteRoles.Role.ON_TERTIARY, new int[]{android.R.color.system_on_tertiary_light, android.R.color.system_on_tertiary_dark});
        RESOURCES.put(PaletteRoles.Role.TERTIARY_CONTAINER, new int[]{android.R.color.system_tertiary_container_light, android.R.color.system_tertiary_container_dark});
        RESOURCES.put(PaletteRoles.Role.ON_TERTIARY_CONTAINER, new int[]{android.R.color.system_on_tertiary_container_light, android.R.color.system_on_tertiary_container_dark});
        RESOURCES.put(PaletteRoles.Role.SURFACE, new int[]{android.R.color.system_surface_light, android.R.color.system_surface_dark});
        RESOURCES.put(PaletteRoles.Role.ON_SURFACE, new int[]{android.R.color.system_on_surface_light, android.R.color.system_on_surface_dark});
        RESOURCES.put(PaletteRoles.Role.SURFACE_VARIANT, new int[]{android.R.color.system_surface_variant_light, android.R.color.system_surface_variant_dark});
        RESOURCES.put(PaletteRoles.Role.ON_SURFACE_VARIANT, new int[]{android.R.color.system_on_surface_variant_light, android.R.color.system_on_surface_variant_dark});
        RESOURCES.put(PaletteRoles.Role.OUTLINE, new int[]{android.R.color.system_outline_light, android.R.color.system_outline_dark});
        RESOURCES.put(PaletteRoles.Role.ERROR, new int[]{android.R.color.system_error_light, android.R.color.system_error_dark});
        RESOURCES.put(PaletteRoles.Role.ON_ERROR, new int[]{android.R.color.system_on_error_light, android.R.color.system_on_error_dark});
        RESOURCES.put(PaletteRoles.Role.ERROR_CONTAINER, new int[]{android.R.color.system_error_container_light, android.R.color.system_error_container_dark});
        RESOURCES.put(PaletteRoles.Role.ON_ERROR_CONTAINER, new int[]{android.R.color.system_on_error_container_light, android.R.color.system_on_error_container_dark});
    }

    static String run(Context context) throws Exception {
        String theme = Settings.Secure.getString(context.getContentResolver(), "theme_customization_overlay_packages");
        check(theme != null, "Managed theme present");
        JSONObject json = new JSONObject(theme);
        check(json.optBoolean("_nothing_accent_managed"), "Only compare a palette this app manages");
        String style = json.optString("android.theme.customization.theme_style");
        check("TONAL_SPOT".equals(style), "Current firmware proof is TONAL_SPOT");
        String hex = json.optString("android.theme.customization.system_palette");
        int seed = ColorSettings.parseColor("#" + hex);

        long started = System.nanoTime();
        PaletteRoles roles = NativePaletteGenerator.generate(new PaletteSource(List.of(seed)), style);
        long first = (System.nanoTime() - started) / 1_000_000;
        long again = System.nanoTime();
        check(roles.equals(NativePaletteGenerator.generate(new PaletteSource(List.of(seed)), style)), "Deterministic repeat");
        long cached = (System.nanoTime() - again) / 1_000_000;

        int mismatches = 0;
        for (Map.Entry<PaletteRoles.Role, int[]> entry : RESOURCES.entrySet()) {
            for (int night = 0; night < 2; night++) {
                int expected = context.getColor(entry.getValue()[night]);
                int actual = roles.color(entry.getKey(), night == 1);
                if (actual != expected) {
                    mismatches++;
                    System.out.println("MISMATCH " + entry.getKey() + (night == 1 ? " dark" : " light")
                            + " generated=" + Integer.toHexString(actual) + " system=" + Integer.toHexString(expected));
                }
            }
        }
        check(mismatches == 0, "All 42 roles match the applied system palette, mismatches=" + mismatches);

        PaletteSource triple = new PaletteSource(List.of(seed, 0xff0077ff, 0xff00aa55));
        PaletteRoles three = NativePaletteGenerator.generate(triple, style);
        check(three.color(PaletteRoles.Role.PRIMARY, false) == roles.color(PaletteRoles.Role.PRIMARY, false),
                "Triple keeps the first source as primary");
        check(three.color(PaletteRoles.Role.SURFACE, true) == roles.color(PaletteRoles.Role.SURFACE, true),
                "Triple keeps neutral surface from the first source");
        check(three.color(PaletteRoles.Role.ERROR, false) == roles.color(PaletteRoles.Role.ERROR, false),
                "Triple keeps the independent error palette");
        check(three.color(PaletteRoles.Role.SECONDARY, false) != roles.color(PaletteRoles.Role.SECONDARY, false),
                "Second source changes secondary roles");
        check(three.color(PaletteRoles.Role.TERTIARY, false) != roles.color(PaletteRoles.Role.TERTIARY, false),
                "Third source changes tertiary roles");

        for (String other : new String[]{"VIBRANT", "EXPRESSIVE", "SPRITZ", "RAINBOW", "FRUIT_SALAD", "MONOCHROMATIC"}) {
            PaletteRoles generated = NativePaletteGenerator.generate(new PaletteSource(List.of(seed)), other);
            check(generated.light().size() == PaletteRoles.Role.values().length, other + " complete light roles");
            check(generated.dark().size() == PaletteRoles.Role.values().length, other + " complete dark roles");
        }
        PaletteRoles grey = NativePaletteGenerator.generate(new PaletteSource(List.of(0xff808080)), "MONOCHROMATIC");
        check(grey.color(PaletteRoles.Role.SURFACE, false) != grey.color(PaletteRoles.Role.SURFACE, true),
                "Grey source still yields distinct light/dark surfaces");
        try {
            NativePaletteGenerator.generate(new PaletteSource(List.of(seed)), "CONTENT");
            throw new AssertionError("Unsupported style must not be invented");
        } catch (NativePaletteGenerator.Unavailable expected) { }

        return "Firmware generator: all 42 light/dark roles match the applied TONAL_SPOT palette for #" + hex
                + "; deterministic/cached, triple replaces only secondary/tertiary, other styles complete, "
                + "unsupported style refused; first=" + first + "ms cached=" + cached + "ms; read-only";
    }

    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
