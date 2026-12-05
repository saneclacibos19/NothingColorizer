package dev.astra.nothingaccenticons;

/** Theme shade selection only. Battery states and thresholds remain entirely in SystemUI. */
final class StatusBarColors {
    static int headerTextShade(String style, int color) {
        if (style == null) return 0;
        return switch (style) {
            case "com.android.systemui:style/TextAppearance.QS.Status.NT_CLOCK",
                    "com.android.systemui:style/TextAppearance.QS.Status.NT_DATE",
                    "com.android.systemui:style/TextAppearance.QS.Status.NT_BATTERY" -> foregroundShade(color);
            default -> 0;
        };
    }

    static int foregroundShade(int color) {
        if ((color >>> 24) == 0) return 0;
        int red = (color >> 16) & 255, green = (color >> 8) & 255, blue = color & 255;
        int max = Math.max(red, Math.max(green, blue));
        int min = Math.min(red, Math.min(green, blue));
        // Same warm-white allowance as WidgetTint: Iconify themes reach about #feeee4.
        return max - min > 32 ? 0 : max >= 128 ? 100 : 700;
    }

    static int shade(String getter, int original) {
        return switch (getter) {
            case "getActiveFill" -> 100;
            case "getErrorFill" -> 700;
            case "getFg", "getFill", "getFillOnly" -> foregroundShade(original);
            default -> 0; // Includes getWarnFill: keep stock power-saving yellow.
        };
    }
}
