package dev.astra.nothingaccenticons;

public final class VolumeColorsTest {
    public static void main(String[] args) {
        int grey = 0xff85877b, accent = 0xffd3ee83, red = 0xffd71921;
        check(VolumeColors.rowIcon(grey, grey, accent, false, false, true) == accent,
                "Collapsed row icon is accented");
        check(VolumeColors.rowIcon(grey, grey, accent, true, true, true) == accent,
                "Expanded active row icon is accented");
        check(VolumeColors.rowIcon(accent, grey, accent, true, false, true) == grey,
                "Expanding restores inactive row icon");
        check(VolumeColors.rowIcon(accent, grey, accent, true, true, false) == grey,
                "Disabled expanded row stays inactive");
        check(VolumeColors.rowIcon(grey, grey, accent, false, false, false) == accent,
                "Collapsed icons retain accent even for a muted row");
        check(VolumeColors.rowIcon(red, grey, accent, false, true, true) == red,
                "Preserve super-volume warning red");
        System.out.println("VolumeColors: all checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
