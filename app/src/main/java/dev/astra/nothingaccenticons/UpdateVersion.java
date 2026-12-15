package dev.astra.nothingaccenticons;

import java.util.ArrayList;
import java.util.List;

/** Numeric comparison of release tags such as v0.10.0 and app version names such as 0.9.0. */
final class UpdateVersion {
    private UpdateVersion() { }

    static int compare(String left, String right) {
        List<Integer> a = numbers(left), b = numbers(right);
        for (int i = 0; i < Math.max(a.size(), b.size()); i++) {
            int x = i < a.size() ? a.get(i) : 0;
            int y = i < b.size() ? b.get(i) : 0;
            if (x != y) return Integer.compare(x, y);
        }
        return 0;
    }

    static boolean matches(String tag, String version) {
        return tag.replaceFirst("^v", "").equals(version);
    }

    private static List<Integer> numbers(String version) {
        if (!version.matches("v?[0-9]+(\\.[0-9]+)*")) throw new IllegalArgumentException("Invalid version");
        List<Integer> result = new ArrayList<>();
        for (String part : version.replaceFirst("^v", "").split("\\.")) result.add(Integer.parseInt(part));
        return result;
    }
}
