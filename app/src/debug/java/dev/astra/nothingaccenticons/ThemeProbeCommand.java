package dev.astra.nothingaccenticons;

/** Diagnostic protocol only; never packaged in release. Modes are UiModeManager NO/YES. */
final class ThemeProbeCommand {
    static boolean accept(String value, long now, int current, int user) {
        if (user != 0 || value == null) return false;
        String[] parts = value.split(":", -1);
        if (parts.length != 4 || parts[0].isEmpty()) return false;
        try {
            int expected = Integer.parseInt(parts[1]), target = Integer.parseInt(parts[2]);
            long expires = Long.parseLong(parts[3]);
            return (expected == 1 || expected == 2) && (target == 1 || target == 2)
                    && expected != target && current == expected && expires > now && expires - now <= 5000;
        } catch (NumberFormatException invalid) { return false; }
    }
}
