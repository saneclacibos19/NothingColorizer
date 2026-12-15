package dev.astra.nothingaccenticons;

import java.util.ArrayList;
import java.util.List;

/** Numeric comparison of release tags such as v0.10.0 and app version names such as 0.9.0. */
final class UpdateVersion {
    private UpdateVersion() { }

    static int compare(String left, String right) {
        List<Integer> a = numbers(left), b = numbers(right);
        if (a.isEmpty() || b.isEmpty()) throw new IllegalArgumentException("No version number");
        for (int i = 0; i < Math.max(a.size(), b.size()); i++) {
            int x = i < a.size() ? a.get(i) : 0;
            int y = i < b.size() ? b.get(i) : 0;
            if (x != y) return Integer.compare(x, y);
        }
        return 0;
    }

    private static List<Integer> numbers(String version) {
        List<Integer> result = new ArrayList<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\d+").matcher(version);
        while (matcher.find()) {
            try { result.add(Integer.parseInt(matcher.group())); }
            catch (NumberFormatException error) { result.clear(); return result; }
        }
        return result;
    }
}
