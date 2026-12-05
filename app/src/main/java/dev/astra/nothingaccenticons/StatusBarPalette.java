package dev.astra.nothingaccenticons;

/** Retain stock endpoints, never yesterday's accent, across palette changes. */
record StatusBarPalette(int lightStock, int darkStock) {
    int light(int accent) { return tint(lightStock, accent); }
    int dark(int accent) { return tint(darkStock, accent); }
    private static int tint(int stock, int accent) {
        return StatusBarColors.foregroundShade(stock) == 0 ? stock : WidgetTint.apply(stock, accent);
    }
}
