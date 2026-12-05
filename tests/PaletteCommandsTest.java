package dev.astra.nothingaccenticons;

public final class PaletteCommandsTest {
    public static void main(String[] args) {
        var colors = PaletteCommands.parseOverrides("accent1_100=#abcdef\nneutral2_900=#000000\n");
        check(colors.size() == 2, "Two overrides");
        String xml = PaletteCommands.overlayXml(colors);
        check(xml.contains("target=\"color/system_accent1_100\" value=\"0xffabcdef\""), "Correct target/type/value");
        for (String bad : new String[]{"accent1_101=#ffffff", "accent4_100=#ffffff", "accent1_100=#123",
                "accent1_100=#ffffff\naccent1_100=#000000", "accent1_100;id=#ffffff", "unknown=#ffffff"}) {
            try { PaletteCommands.parseOverrides(bad); throw new AssertionError("Accepted " + bad); }
            catch (IllegalArgumentException expected) { }
        }
        check(PaletteCommands.quote("a'b").equals("'a'\\''b'"), "Quote shell metacharacters");
        check(PaletteCommands.parseOverrides("").isEmpty(), "Empty overrides are allowed");
        System.out.println("PaletteCommands: all checks passed");
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
