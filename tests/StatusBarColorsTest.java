package dev.astra.nothingaccenticons;

public final class StatusBarColorsTest {
    public static void main(String[] args) {
        check(StatusBarColors.shade("getActiveFill", 0xff1db159) == 100, "Charging takes the light accent");
        check(StatusBarColors.shade("getErrorFill", 0xffd71921) == 700, "Low battery takes the dark accent");
        check(StatusBarColors.shade("getWarnFill", 0xffffc700) == 0, "Keep stock power-saving yellow");
        for (String getter : new String[]{"getFg", "getFill", "getFillOnly"}) {
            check(StatusBarColors.shade(getter, 0xffffffff) == 100, "Light foreground: " + getter);
            check(StatusBarColors.shade(getter, 0xff000000) == 700, "Dark foreground: " + getter);
        }
        for (String getter : new String[]{"getBg", "getAttrFill", "getCutoutOverlayFill", "hashCode"}) {
            check(StatusBarColors.shade(getter, 0xffffffff) == 0, "Preserve backgrounds/cutouts: " + getter);
        }
        check(StatusBarColors.foregroundShade(0xebffffff) == 100, "Light status icons");
        check(StatusBarColors.foregroundShade(0x99000000) == 700, "Dark status icons");
        check(StatusBarColors.foregroundShade(0x00ffffff) == 0, "Keep transparent elements");
        for (int color : new int[]{0xff1db159, 0xffd71921, 0xffffc700, 0xff3399ff}) {
            check(StatusBarColors.foregroundShade(color) == 0, "Keep semantic icon colors");
        }
        check(WidgetTint.apply(0x99ffffff, 0xffd3ee83) == 0x99d3ee83, "Preserve status icon opacity");
        for (String style : new String[]{"NT_CLOCK", "NT_DATE", "NT_BATTERY"}) {
            String name = "com.android.systemui:style/TextAppearance.QS.Status." + style;
            check(StatusBarColors.headerTextShade(name, 0xffffffff) == 100,
                    "Reapply the light accent after header style resets: " + style);
            check(StatusBarColors.headerTextShade(name, 0xff000000) == 700,
                    "Keep dark header text legible in light theme: " + style);
            check(StatusBarColors.headerTextShade(name, 0xffd71921) == 0,
                    "Preserve semantic header text colors: " + style);
        }
        for (String style : new String[]{null, "", "com.android.systemui:style/TextAppearance.QS.TileLabel",
                "com.android.systemui:style/BatteryPercentage",
                "other.package:style/TextAppearance.QS.Status.NT_CLOCK",
                "com.android.systemui:color/TextAppearance.QS.Status.NT_DATE"}) {
            check(StatusBarColors.headerTextShade(style, 0xffffffff) == 0,
                    "Leave text outside the shade header untouched: " + style);
        }
        System.out.println("StatusBarColors: all checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
