package dev.astra.nothingaccenticons;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.os.Debug;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.IntFunction;

/** Android-only check and software-rendering microbenchmark, not a Launcher/SystemUI or GPU benchmark. */
public final class FilterReuseDeviceTest {
    private static final int ACCENT = 0xffd3ee83;

    public static void main(String[] args) {
        check("lighting", color -> new LightingColorFilter(color, 0));
        check("porter-duff", color -> new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        DrawMethodLookupTest.main(args);
        benchmarkDiscovery();
        benchmarkReports();
        System.out.println("PASS: repeated draws, palette changes, method discovery and filter restoration");
    }

    private static void benchmarkReports() {
        Set<String> baselineNames = new HashSet<>(), reusedNames = new HashSet<>();
        String[] names = {"clock_hour", "clock_minute", "lv_news", "startup_cover"};
        for (String name : names) {
            baselineNames.add("graphic:" + name);
            reusedNames.add(name);
        }
        for (int warmup = 0; warmup < 5; warmup++) {
            measureReports(baselineNames, names, true);
            measureReports(reusedNames, names, false);
        }
        long[] baseline = new long[9], reused = new long[9];
        for (int run = 0; run < baseline.length; run++) {
            if ((run & 1) == 0) {
                baseline[run] = measureReports(baselineNames, names, true);
                reused[run] = measureReports(reusedNames, names, false);
            } else {
                reused[run] = measureReports(reusedNames, names, false);
                baseline[run] = measureReports(baselineNames, names, true);
            }
        }
        Arrays.sort(baseline);
        Arrays.sort(reused);
        System.out.println("diagnostic keys: CPU microseconds / 100,000 repeated reports; prefixed median="
                + baseline[4] / 1000 + " [" + baseline[0] / 1000 + "," + baseline[8] / 1000
                + "], direct median=" + reused[4] / 1000 + " [" + reused[0] / 1000 + "," + reused[8] / 1000 + "]");
    }

    private static long measureReports(Set<String> reports, String[] names, boolean prefix) {
        long start = Debug.threadCpuTimeNanos();
        for (int report = 0; report < 100_000; report++) {
            String name = names[report & 3];
            require(!reports.add(prefix ? "graphic:" + name : name), "Repeated report must not log again");
        }
        return Debug.threadCpuTimeNanos() - start;
    }

    private static void benchmarkDiscovery() {
        DrawMethodLookup lookup = new DrawMethodLookup(Object.class);
        for (Class<?> type : new Class<?>[]{DrawMethodLookupTest.Clock.class, DrawMethodLookupTest.NoDraw.class}) {
            for (int warmup = 0; warmup < 5; warmup++) {
                measureDiscovery(type, lookup, false);
                measureDiscovery(type, lookup, true);
            }
            long[] baseline = new long[9], reused = new long[9];
            for (int run = 0; run < baseline.length; run++) {
                if ((run & 1) == 0) {
                    baseline[run] = measureDiscovery(type, lookup, false);
                    reused[run] = measureDiscovery(type, lookup, true);
                } else {
                    reused[run] = measureDiscovery(type, lookup, true);
                    baseline[run] = measureDiscovery(type, lookup, false);
                }
            }
            Arrays.sort(baseline);
            Arrays.sort(reused);
            System.out.println(type.getSimpleName() + ": CPU microseconds / 10,000 method lookups; reflection median="
                    + baseline[4] / 1000 + " [" + baseline[0] / 1000 + "," + baseline[8] / 1000
                    + "], ClassValue median=" + reused[4] / 1000 + " [" + reused[0] / 1000 + "," + reused[8] / 1000 + "]");
        }
    }

    private static volatile Object discoveredMethod;

    private static long measureDiscovery(Class<?> type, DrawMethodLookup lookup, boolean reuse) {
        long start = Debug.threadCpuTimeNanos();
        for (int layout = 0; layout < 10_000; layout++) {
            if (reuse) discoveredMethod = lookup.find(type);
            else {
                try { discoveredMethod = type.getDeclaredMethod("onDraw", Object.class); }
                catch (NoSuchMethodException ignored) { discoveredMethod = null; }
            }
        }
        return Debug.threadCpuTimeNanos() - start;
    }

    private static void check(String name, IntFunction<ColorFilter> factory) {
        Bitmap bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888);
        try {
            Canvas canvas = new Canvas(bitmap);
            Paint paint = new Paint();
            paint.setColor(0xffffffff);
            int[] creations = {0};
            LastColorValue<ColorFilter> filters = new LastColorValue<>(color -> {
                creations[0]++;
                return factory.apply(color);
            });
            int[] palette = {ACCENT, 0xff83c7ee, ACCENT};
            for (int color : palette) {
                for (int tick = 0; tick < 120; tick++) {
                    ColorFilter original = paint.getColorFilter();
                    paint.setColorFilter(filters.get(color));
                    try {
                        canvas.drawRect(0, 0, 2, 2, paint);
                        require(bitmap.getPixel(0, 0) == color, name + ": later tick lost its color");
                    } finally {
                        paint.setColorFilter(original);
                    }
                    require(paint.getColorFilter() == original, name + ": original filter was not restored");
                }
            }
            require(creations[0] == 3, name + ": expected one replacement per palette transition");
            System.out.println(name + ": 360 real draws / 3 palettes -> " + creations[0] + " filters");

            Map<Paint, LastColorValue<ColorFilter>> slots = Collections.synchronizedMap(new WeakHashMap<>());
            slots.put(paint, new LastColorValue<>(factory));
            for (int warmup = 0; warmup < 5; warmup++) {
                measure(canvas, paint, factory, slots, false);
                measure(canvas, paint, factory, slots, true);
            }
            long[] baseline = new long[9], reused = new long[9];
            for (int run = 0; run < baseline.length; run++) {
                if ((run & 1) == 0) {
                    baseline[run] = measure(canvas, paint, factory, slots, false);
                    reused[run] = measure(canvas, paint, factory, slots, true);
                } else {
                    reused[run] = measure(canvas, paint, factory, slots, true);
                    baseline[run] = measure(canvas, paint, factory, slots, false);
                }
            }
            Arrays.sort(baseline);
            Arrays.sort(reused);
            System.out.println(name + ": CPU microseconds / 10,000 software draws; new-filter median="
                    + baseline[4] / 1000 + " [" + baseline[0] / 1000 + "," + baseline[8] / 1000
                    + "], reused median=" + reused[4] / 1000 + " [" + reused[0] / 1000 + "," + reused[8] / 1000 + "]");
            require(bitmap.getPixel(0, 0) == ACCENT, name + ": benchmark output changed");
        } finally {
            bitmap.recycle();
        }
    }

    private static long measure(Canvas canvas, Paint paint, IntFunction<ColorFilter> factory,
            Map<Paint, LastColorValue<ColorFilter>> slots, boolean reuse) {
        long start = Debug.threadCpuTimeNanos();
        for (int frame = 0; frame < 10_000; frame++) {
            ColorFilter original = paint.getColorFilter();
            paint.setColorFilter(reuse ? slots.get(paint).get(ACCENT) : factory.apply(ACCENT));
            try {
                canvas.drawRect(0, 0, 2, 2, paint);
            } finally {
                paint.setColorFilter(original);
            }
        }
        return Debug.threadCpuTimeNanos() - start;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
