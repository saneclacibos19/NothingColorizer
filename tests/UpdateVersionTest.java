package dev.astra.nothingaccenticons;

final class UpdateVersionTest {
    public static void main(String[] args) {
        check(UpdateVersion.compare("v0.10.0", "0.9.0") > 0, "minor 10 beats 9");
        check(UpdateVersion.compare("v0.8.8", "0.9.0") < 0, "older release is not newer");
        check(UpdateVersion.compare("0.9.0", "v0.9.0") == 0, "v prefix ignored");
        check(UpdateVersion.compare("0.9.0", "0.9") == 0, "missing trailing part is zero");
        check(UpdateVersion.compare("1.0.0", "0.9.9") > 0, "major wins");
        check(UpdateVersion.matches("v0.9.2", "0.9.2"), "matching APK");
        check(!UpdateVersion.matches("v0.9.2", "0.9.1"), "stale APK");
        for (String tag : new String[]{"nightly", "nightly42", "v1.0-rc1", "1..2", "v99999999999"}) {
            try { UpdateVersion.compare(tag, "0.9.0"); throw new AssertionError(tag); }
            catch (IllegalArgumentException expected) { }
        }
        System.out.println("UpdateVersionTest OK");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
