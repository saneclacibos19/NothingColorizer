package dev.astra.nothingaccenticons;

public final class PaletteProbeRequestTest {
    public static void main(String[] args) {
        int[] colors = PaletteProbeRequest.parse("id:1100:bd4e55:0077ff:bd4e55", 1000);
        check(colors[0] == 0xffbd4e55 && colors[1] == 0xff0077ff && colors[2] == 0xffbd4e55, "Three exact opaque seeds");
        check(PaletteProbeRequest.parse("id:1100:off", 1000) == null, "Explicit cleanup");
        for (String invalid : new String[]{"", "id:999:off", "id:999999:off", "id:1100:on", ":1100:off",
                "id:1100:bd4e55:0077ff", "id:1100:bd4e55:zzzzzz:bd4e55", "id:1100:off:extra"}) {
            try { PaletteProbeRequest.parse(invalid, 1000); throw new AssertionError("Accepted " + invalid); }
            catch (IllegalArgumentException expected) { }
        }
        System.out.println("PaletteProbeRequest: all checks passed");
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
