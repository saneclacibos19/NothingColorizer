package dev.astra.nothingaccenticons;

public final class ThemeProbeCommandTest {
    public static void main(String[] args) {
        check(ThemeProbeCommand.accept("token:2:1:1100", 1000, 2, 0), "Fresh owner request");
        check(!ThemeProbeCommand.accept("token:2:1:1100", 1000, 2, 11), "Reject other users");
        check(!ThemeProbeCommand.accept("token:2:1:1100", 1000, 1, 0), "Require expected initial mode");
        for (String invalid : new String[]{"", "token:2:2:1100", "token:0:1:1100", "token:2:3:1100",
                "token:2:1:999", "token:2:1:999999", "token:2:1:bad", "token:2:1:1100:extra"}) {
            check(!ThemeProbeCommand.accept(invalid, 1000, 2, 0), "Reject invalid/expired request: " + invalid);
        }
        System.out.println("ThemeProbeCommand: all checks passed");
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
