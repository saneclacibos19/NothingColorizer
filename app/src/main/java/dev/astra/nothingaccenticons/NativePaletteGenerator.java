package dev.astra.nothingaccenticons;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Resolves roles with the firmware's own libmonet classes loaded read-only from the installed
 * SystemUI APK. No color math is reimplemented here and nothing is registered or written.
 * Unavailable firmware layout fails explicitly instead of inventing a palette.
 */
final class NativePaletteGenerator {
    static final class Unavailable extends Exception {
        Unavailable(String message) { super(message); }
        Unavailable(String message, Throwable cause) { super(message, cause); }
    }

    private static final String[] APK_PATHS = {
            "/system_ext/priv-app/NothingSystemUI/NothingSystemUI.apk",
            "/system/priv-app/NothingSystemUI/NothingSystemUI.apk",
            "/product/priv-app/NothingSystemUI/NothingSystemUI.apk"
    };
    private static final int GOOGLE_BLUE = 0xff1b6ef3;
    /** Style name -> firmware scheme class and Variant constant. */
    private static final Map<String, String[]> STYLES = new LinkedHashMap<>();
    static {
        STYLES.put("TONAL_SPOT", new String[]{"SchemeTonalSpot", "TONAL_SPOT"});
        STYLES.put("VIBRANT", new String[]{"SchemeVibrant", "VIBRANT"});
        STYLES.put("EXPRESSIVE", new String[]{"SchemeExpressive", "EXPRESSIVE"});
        STYLES.put("SPRITZ", new String[]{"SchemeNeutral", "NEUTRAL"});
        STYLES.put("RAINBOW", new String[]{"SchemeRainbow", "RAINBOW"});
        STYLES.put("FRUIT_SALAD", new String[]{"SchemeFruitSalad", "FRUIT_SALAD"});
        STYLES.put("MONOCHROMATIC", new String[]{"SchemeMonochrome", "MONOCHROME"});
    }
    private static final Map<PaletteRoles.Role, String> ROLE_METHODS = new EnumMap<>(PaletteRoles.Role.class);
    static {
        ROLE_METHODS.put(PaletteRoles.Role.PRIMARY, "primary");
        ROLE_METHODS.put(PaletteRoles.Role.ON_PRIMARY, "onPrimary");
        ROLE_METHODS.put(PaletteRoles.Role.PRIMARY_CONTAINER, "primaryContainer");
        ROLE_METHODS.put(PaletteRoles.Role.ON_PRIMARY_CONTAINER, "onPrimaryContainer");
        ROLE_METHODS.put(PaletteRoles.Role.SECONDARY, "secondary");
        ROLE_METHODS.put(PaletteRoles.Role.ON_SECONDARY, "onSecondary");
        ROLE_METHODS.put(PaletteRoles.Role.SECONDARY_CONTAINER, "secondaryContainer");
        ROLE_METHODS.put(PaletteRoles.Role.ON_SECONDARY_CONTAINER, "onSecondaryContainer");
        ROLE_METHODS.put(PaletteRoles.Role.TERTIARY, "tertiary");
        ROLE_METHODS.put(PaletteRoles.Role.ON_TERTIARY, "onTertiary");
        ROLE_METHODS.put(PaletteRoles.Role.TERTIARY_CONTAINER, "tertiaryContainer");
        ROLE_METHODS.put(PaletteRoles.Role.ON_TERTIARY_CONTAINER, "onTertiaryContainer");
        ROLE_METHODS.put(PaletteRoles.Role.SURFACE, "surface");
        ROLE_METHODS.put(PaletteRoles.Role.ON_SURFACE, "onSurface");
        ROLE_METHODS.put(PaletteRoles.Role.SURFACE_VARIANT, "surfaceVariant");
        ROLE_METHODS.put(PaletteRoles.Role.ON_SURFACE_VARIANT, "onSurfaceVariant");
        ROLE_METHODS.put(PaletteRoles.Role.OUTLINE, "outline");
        ROLE_METHODS.put(PaletteRoles.Role.ERROR, "error");
        ROLE_METHODS.put(PaletteRoles.Role.ON_ERROR, "onError");
        ROLE_METHODS.put(PaletteRoles.Role.ERROR_CONTAINER, "errorContainer");
        ROLE_METHODS.put(PaletteRoles.Role.ON_ERROR_CONTAINER, "onErrorContainer");
    }

    private static volatile Engine engine;
    private static String cacheKey;
    private static PaletteRoles cacheValue;

    private NativePaletteGenerator() { }

    static boolean supports(String style) { return STYLES.containsKey(style); }

    /** Ten deterministic triples derived from up to three wallpaper colors, using native HCT. */
    static java.util.List<PaletteSource> wallpaperVariants(java.util.List<Integer> wallpaperColors)
            throws Unavailable {
        if (wallpaperColors.isEmpty() || wallpaperColors.size() > 3)
            throw new IllegalArgumentException("Нужно от одного до трёх цветов обоев");
        return engine().variants(wallpaperColors);
    }

    static PaletteRoles generate(PaletteSource source, String style) throws Unavailable {
        if (!supports(style)) throw new Unavailable("Стиль " + style + " не поддержан генератором");
        String key = style + "|" + source.colors();
        synchronized (NativePaletteGenerator.class) {
            if (key.equals(cacheKey)) return cacheValue;
        }
        PaletteRoles roles = engine().resolve(source, style);
        synchronized (NativePaletteGenerator.class) { cacheKey = key; cacheValue = roles; }
        return roles;
    }

    private static Engine engine() throws Unavailable {
        Engine current = engine;
        if (current != null) return current;
        synchronized (NativePaletteGenerator.class) {
            if (engine == null) engine = Engine.load();
            return engine;
        }
    }

    private static final class Engine {
        private final Class<?> hct, tonalPalette, dynamicScheme, dynamicColor, variant;
        private final Constructor<?> scheme, dynamic;
        private final Method fromInt, fromHueAndChroma, getHue, getChroma, getArgb;
        private final Method fromHueChromaTone, toInt;
        private final Object colors;
        private final Map<PaletteRoles.Role, Method> roles = new EnumMap<>(PaletteRoles.Role.class);

        private Engine(ClassLoader loader) throws ReflectiveOperationException {
            hct = Class.forName("com.google.ux.material.libmonet.hct.Hct", true, loader);
            tonalPalette = Class.forName("com.google.ux.material.libmonet.palettes.TonalPalette", true, loader);
            dynamicScheme = Class.forName("com.google.ux.material.libmonet.dynamiccolor.DynamicScheme", true, loader);
            dynamicColor = Class.forName("com.google.ux.material.libmonet.dynamiccolor.DynamicColor", true, loader);
            variant = Class.forName("com.google.ux.material.libmonet.dynamiccolor.Variant", true, loader);
            Class<?> material = Class.forName("com.google.ux.material.libmonet.dynamiccolor.MaterialDynamicColors", true, loader);
            fromInt = hct.getMethod("fromInt", int.class);
            fromHueAndChroma = tonalPalette.getMethod("fromHueAndChroma", double.class, double.class);
            getHue = hct.getMethod("getHue");
            getChroma = hct.getMethod("getChroma");
            fromHueChromaTone = hct.getMethod("from", double.class, double.class, double.class);
            toInt = hct.getMethod("toInt");
            getArgb = dynamicColor.getMethod("getArgb", dynamicScheme);
            scheme = Class.forName("com.google.ux.material.libmonet.scheme.SchemeTonalSpot", true, loader)
                    .getConstructor(hct, boolean.class, double.class);
            dynamic = dynamicScheme.getConstructor(hct, variant, boolean.class, double.class,
                    tonalPalette, tonalPalette, tonalPalette, tonalPalette, tonalPalette, Optional.class);
            colors = material.getConstructor().newInstance();
            for (Map.Entry<PaletteRoles.Role, String> entry : ROLE_METHODS.entrySet()) {
                roles.put(entry.getKey(), material.getMethod(entry.getValue()));
            }
        }

        static Engine load() throws Unavailable {
            File apk = null;
            for (String path : APK_PATHS) {
                File candidate = new File(path);
                if (candidate.isFile() && candidate.canRead()) { apk = candidate; break; }
            }
            if (apk == null) throw new Unavailable("Не найден системный Monet в прошивке");
            try {
                ClassLoader loader = new dalvik.system.DexClassLoader(apk.getAbsolutePath(), null, null,
                        NativePaletteGenerator.class.getClassLoader());
                return new Engine(loader);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                throw new Unavailable("Генератор палитры прошивки недоступен: " + error, error);
            }
        }

        java.util.List<PaletteSource> variants(java.util.List<Integer> wallpaperColors) throws Unavailable {
            try {
                double[] hues = new double[3];
                double[] chromas = new double[3];
                for (int i = 0; i < wallpaperColors.size(); i++) {
                    Object value = fromInt.invoke(null, (int) wallpaperColors.get(i));
                    hues[i] = hue(value);
                    chromas[i] = chromaOfHct(value);
                }
                if (wallpaperColors.size() == 1) {
                    hues[1] = (hues[0] + 60) % 360; hues[2] = (hues[0] + 120) % 360;
                    chromas[1] = 0; chromas[2] = 0;
                } else if (wallpaperColors.size() == 2) {
                    hues[2] = (hues[1] + 60) % 360; chromas[2] = 0;
                }
                double[] minimum = {48, 32, 40};
                java.util.List<PaletteSource> result = new java.util.ArrayList<>(10);
                for (int variant = 0; variant < 10; variant++) {
                    double shift = variant * 36.0;
                    java.util.List<Integer> colors = new java.util.ArrayList<>(3);
                    for (int i = 0; i < 3; i++) {
                        // Keep the wallpaper hue family; lift very low chroma so variants stay distinct.
                        double chroma = Math.max(chromas[i], minimum[i]);
                        colors.add((int) toInt.invoke(fromHueChromaTone.invoke(null,
                                (hues[i] + shift) % 360.0, chroma, 50.0)));
                    }
                    result.add(new PaletteSource(colors));
                }
                return java.util.List.copyOf(result);
            } catch (InvocationTargetException error) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                throw new Unavailable("Нативный HCT отказал: " + cause, cause);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                throw new Unavailable("Нативный HCT несовместим: " + error, error);
            }
        }

        PaletteRoles resolve(PaletteSource source, String style) throws Unavailable {
            try {
                List<Integer> seeds = source.colors();
                Object primaryHct = hct(seeds.get(0), style);
                Object scheme = styleScheme(style, primaryHct);
                Object primary = field(scheme, "primaryPalette");
                Object secondary = field(scheme, "secondaryPalette");
                Object tertiary = field(scheme, "tertiaryPalette");
                Object neutral = field(scheme, "neutralPalette");
                Object neutralVariant = field(scheme, "neutralVariantPalette");
                if (seeds.size() == 3) {
                    // Same replacement the proven probe performed: keep neutral/error/style,
                    // take hue from each independent source and chroma from this style.
                    secondary = fromHueAndChroma.invoke(null, hue(hct(seeds.get(1), style)),
                            chromaOfPalette(secondary));
                    tertiary = fromHueAndChroma.invoke(null, hue(hct(seeds.get(2), style)),
                            chromaOfPalette(tertiary));
                }
                Object variantValue = null;
                for (Object constant : variant.getEnumConstants()) {
                    if (((Enum<?>) constant).name().equals(STYLES.get(style)[1])) variantValue = constant;
                }
                if (variantValue == null) throw new Unavailable("Нет Variant " + STYLES.get(style)[1]);
                Map<PaletteRoles.Role, Integer> light = snapshot(primaryHct, variantValue, false,
                        primary, secondary, tertiary, neutral, neutralVariant);
                Map<PaletteRoles.Role, Integer> dark = snapshot(primaryHct, variantValue, true,
                        primary, secondary, tertiary, neutral, neutralVariant);
                return new PaletteRoles(light, dark);
            } catch (InvocationTargetException error) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                throw new Unavailable("Нативный генератор отказал: " + cause, cause);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                throw new Unavailable("Нативный генератор несовместим: " + error, error);
            }
        }

        private Map<PaletteRoles.Role, Integer> snapshot(Object sourceHct, Object variantValue,
                boolean dark, Object primary, Object secondary, Object tertiary, Object neutral,
                Object neutralVariant) throws ReflectiveOperationException, Unavailable {
            Object scheme = dynamic.newInstance(sourceHct, variantValue, dark, 0.0d,
                    primary, secondary, tertiary, neutral, neutralVariant, Optional.empty());
            Map<PaletteRoles.Role, Integer> values = new EnumMap<>(PaletteRoles.Role.class);
            for (Map.Entry<PaletteRoles.Role, Method> entry : roles.entrySet()) {
                Object color = entry.getValue().invoke(colors);
                int argb = (int) getArgb.invoke(color, scheme);
                if ((argb >>> 24) != 255) throw new Unavailable("Роль " + entry.getKey() + " не непрозрачна");
                values.put(entry.getKey(), argb);
            }
            return values;
        }

        private Object styleScheme(String style, Object sourceHct) throws ReflectiveOperationException {
            String name = STYLES.get(style)[0];
            Class<?> type = Class.forName("com.google.ux.material.libmonet.scheme." + name, true,
                    scheme.getDeclaringClass().getClassLoader());
            return type.getConstructor(hct, boolean.class, double.class).newInstance(sourceHct, false, 0.0d);
        }

        private Object hct(int color, String style) throws ReflectiveOperationException {
            int seed = color;
            // Firmware rule: zero or near-grey sources (except CONTENT) fall back to Google blue.
            Object candidate = fromInt.invoke(null, seed);
            if (seed == 0 || chromaOfHct(candidate) < 5.0d) seed = GOOGLE_BLUE;
            return fromInt.invoke(null, seed);
        }

        private double hue(Object hctValue) throws ReflectiveOperationException {
            return (double) getHue.invoke(hctValue);
        }

        private double chromaOfHct(Object hctValue) throws ReflectiveOperationException {
            return (double) getChroma.invoke(hctValue);
        }

        private double chromaOfPalette(Object palette) throws ReflectiveOperationException {
            return (double) tonalPalette.getMethod("getChroma").invoke(palette);
        }

        private static Object field(Object target, String name) throws ReflectiveOperationException {
            return target.getClass().getField(name).get(target);
        }
    }
}
