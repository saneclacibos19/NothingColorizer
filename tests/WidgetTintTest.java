package dev.astra.nothingaccenticons;

public final class WidgetTintTest {
    public static void main(String[] args) {
        String widgets = "com.nothing.hearthstone:color/";
        String weather = "com.nothing.weather:color/";
        for (String name : new String[]{widgets + "date_date_text_color",
                widgets + "digital_clock_text_color", widgets + "analog_clock_bold_hour_color",
                widgets + "battery_text_color", weather + "widget_text_color",
                weather + "widget_icon_fill_color"}) {
            check(WidgetTint.shouldTint(name, 0xffedece1), "Tint white widget content: " + name);
        }
        for (String name : new String[]{null, "", widgets + "date_date_bg_color",
                widgets + "analog_clock_bg_color", widgets + "white",
                weather + "widget_bg_color", weather + "widget_warning_text_color",
                "com.other.widgets:color/digital_clock_text_color",
                "android:color/system_neutral1_50"}) {
            check(!WidgetTint.shouldTint(name, 0xffffffff), "Preserve background/other resources: " + name);
        }
        String text = widgets + "date_date_text_color";
        for (int day : new int[]{0xff221919, 0xff191c1e, 0x80221919}) {
            check(WidgetTint.shouldTintText(WidgetKinds.Kind.CALENDAR, day),
                    "Calendar native day text is foreground");
            check(!WidgetTint.shouldTintText(WidgetKinds.Kind.PHOTO, day),
                    "Calendar day exception does not extend to other widgets");
            check(!WidgetTint.isLightNeutral(day), "Dark calendar exception is not a global filter");
        }
        for (int untouched : new int[]{0x00221919, 0xffd71921, 0xff382e2e, 0xff000000}) {
            check(!WidgetTint.shouldTintText(WidgetKinds.Kind.CALENDAR, untouched),
                    "Preserve transparent, warning and unrelated dark text");
        }
        check(WidgetTint.shouldTint(text, 0xffffedec), "Tint observed Nothing calendar off-white");
        check(WidgetTint.isLightNeutral(0x80ffedec), "Recognize faded native off-white");
        check(!WidgetTint.isLightNeutral(0x00ffedec), "Transparent native off-white stays excluded");
        check(!WidgetTint.isLightNeutral(0xfffff3c8), "Do not widen eligibility for a warm yellow");
        check(!WidgetTint.isLightNeutral(0xffffdcc5), "Never treat the accent itself as a stock white");
        // Iconify themes that tint the system white warm resolve it to about #feeee4.
        check(WidgetTint.isLightNeutral(0xfffeeee4), "Recognize the warm theme white");
        // The themed Tokyo Night build resolves the neutral tone to a blue-tinted off-white;
        // dot-matrix widgets were left uncoloured while the 32 bound rejected it.
        check(WidgetTint.isLightNeutral(0xffd6ddf8), "Recognize the cooled theme white");
        check(WidgetTint.shouldTint(widgets + "battery_device_primary_color", 0xffd6ddf8),
                "Tint the battery dot matrix on a cooled theme");
        check(WidgetTint.isLightNeutral(0xffffeee4), "Recognize the warm volume white");
        check(WidgetTint.shouldTint(widgets + "date_date_text_color", 0xfffeeee4),
                "Tint the date widget on a warm theme");
        check(WidgetTint.shouldTint(widgets + "pedometer_group_icon_color", 0xfffeeee4),
                "Tint the walking figure of the pedometer widget");
        check(WidgetTint.darken(0xffffdcc5, 90) == 0xffe5c6b1,
                "Darker container keeps the hue of the tile");
        check(WidgetTint.darken(0x80ffdcc5, 90) == 0x80e5c6b1, "Darker container keeps its opacity");
        check(!WidgetTint.shouldTint(widgets + "date_date_bg_color", 0xffffedec),
                "Native off-white background stays excluded");
        for (int color : new int[]{0x00ffffff, 0xff151610, 0xffd71921, 0xffffc700, 0xff808080}) {
            check(!WidgetTint.shouldTint(text, color), "Preserve transparent/dark/semantic colors");
        }
        check(WidgetTint.shouldTint(text, 0x80f2f2f2), "Tint translucent white text");
        check(WidgetTint.apply(0x80f2f2f2, 0xffd3ee83) == 0x80d3ee83,
                "Preserve opacity for faded and secondary text");
        check(WidgetTint.apply(0xfff2f2f2, 0xff83c7ee) == 0xff83c7ee,
                "Use the supplied current accent, not the first color");
        check(WidgetTint.apply(0xebffffff, 0xffd3ee83) == 0xebd3ee83,
                "Preserve the navigation handle's stock light opacity");
        check(WidgetTint.apply(0x99000000, 0xff394d00) == 0x99394d00,
                "Preserve the navigation handle's stock dark opacity");
        for (String pkg : new String[]{"com.nothing.hearthstone", "com.nothing.weather",
                "com.nothing.thirdparty", "com.nothing.cardservice", "com.nothing.camera", "com.nothing.soundrecorder"}) {
            check(WidgetTint.isWidgetPackage(pkg), "Native widget package: " + pkg);
        }
        check(!WidgetTint.isWidgetPackage("com.nothing.launcher"), "Leave launcher text alone");
        check(!WidgetTint.isWidgetPackage("com.other.widgets"), "Leave third-party widgets alone");
        check(!WidgetTint.isLightNeutral(0xffd71921), "Keep red indicators");
        for (String image : new String[]{"photo", "album_cover", "news_thumbnail", "avatar", "artwork"}) {
            check(!WidgetTint.isForegroundField(image), "Do not recolor image content: " + image);
        }
        for (String view : new String[]{"mBackground", "bgPaint", "shadowPaint", "borderDrawable"}) {
            check(!WidgetTint.isForegroundField(view), "Do not recolor backgrounds: " + view);
        }
        check(WidgetTint.isForegroundField("icon_ql_weather"), "Icons are foreground");
        check(WidgetTint.isForegroundField("startup_cover"), "Media note is not album artwork");
        for (String field : new String[]{"mBACKGROUND", "BgPaint", "SHADOW", "Border",
                "Photo", "ALBUM", "Cover", "ThumbNAIL", "AVATAR", "ArtWork", "Preview"}) {
            check(!WidgetTint.isForegroundField(field), "Exclusions ignore case: " + field);
        }
        check(!WidgetTint.isForegroundField("STARTUP_COVER"), "Only the exact media-note name is exempt");
        check(WidgetTint.isForegroundField(""), "Keep unnamed foreground fields eligible");
        java.util.Locale locale = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"));
            check(!WidgetTint.isForegroundField("THUMBNAIL"), "Exclusions do not depend on device locale");
            check(WidgetTint.isForegroundField("icon_ql_weather"), "Icons remain eligible in any locale");
        } finally {
            java.util.Locale.setDefault(locale);
        }
        check(WidgetTint.isNeutralGlyph(new int[]{0, 0xffedece1, 0xff151610}), "Glyph may contain dark cutouts");
        check(WidgetTint.isNeutralGlyph(new int[]{0xff92958a, 0}), "Grey clock hand is neutral");
        check(WidgetTint.isNeutralGlyph(new int[]{0xffedece1, 0x2040ff10}), "Ignore low-alpha edge rounding");
        check(!WidgetTint.isNeutralGlyph(new int[]{0xffedece1, 0xffd71921}), "Keep semantic colors");
        check(!WidgetTint.isNeutralGlyph(new int[]{0, 0xff151610}), "Do not tint empty/dark-only images");
        check(WidgetTint.shade(0xff999999, 0xffd3ee83) == 0xff7e8e4e, "Keep the minute hand darker");
        check(WidgetTint.shade(0x80999999, 0xffd3ee83) == 0x807e8e4e, "Preserve hand opacity");
        System.out.println("WidgetTint: all checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
