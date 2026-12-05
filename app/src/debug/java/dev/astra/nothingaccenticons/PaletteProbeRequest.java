package dev.astra.nothingaccenticons;

/** Diagnostic protocol; expiry applies to accepting a command, not extending its lifetime. */
final class PaletteProbeRequest {
    static int[] parse(String value, long now) {
        if (value == null) throw new IllegalArgumentException("Missing request");
        String[] parts = value.split(":", -1);
        if ((parts.length != 3 && parts.length != 5) || parts[0].isEmpty()) throw new IllegalArgumentException("Invalid request");
        long expires = Long.parseLong(parts[1]);
        if (expires <= now || expires - now > 5000) throw new IllegalArgumentException("Expired request");
        if (parts.length == 3) {
            if (!parts[2].equals("off")) throw new IllegalArgumentException("Invalid cleanup");
            return null;
        }
        int[] seeds = new int[3];
        for (int i = 0; i < seeds.length; i++) {
            if (!parts[2 + i].matches("[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Invalid seed");
            seeds[i] = 0xff000000 | Integer.parseInt(parts[2 + i], 16);
        }
        return seeds;
    }
}
