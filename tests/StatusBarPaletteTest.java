package dev.astra.nothingaccenticons;

public final class StatusBarPaletteTest {
    public static void main(String[] args) {
        StatusBarPalette palette = new StatusBarPalette(0xffffffff, 0xff000000);
        check(palette.light(0xffaaffaa) == 0xffaaffaa, "Initial light endpoint");
        check(palette.light(0xffffaaaa) == 0xffffaaaa, "New palette replaces the initial green endpoint");
        check(palette.dark(0xff220000) == 0xff220000, "Dark endpoint follows the new palette");
        StatusBarPalette semantic = new StatusBarPalette(0xffff0000, 0xff00ff00);
        check(semantic.light(0xffaaaaaa) == 0xffff0000, "Keep semantic red");
        check(semantic.dark(0xffaaaaaa) == 0xff00ff00, "Keep semantic green");
        System.out.println("StatusBarPalette: all checks passed");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
