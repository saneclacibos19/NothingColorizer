package dev.astra.nothingaccenticons;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;

/** Host-only microbenchmark: not a measurement of Android frame time or battery use. */
public final class ForegroundFieldBenchmark {
    private static final String[] NAMES = {
            "icon_ql_weather", "startup_cover", "mBackground", "bgPaint",
            "shadowPaint", "borderDrawable", "photo", "album_cover",
            "news_thumbnail", "avatar", "artwork", "preview", "iv", "clock_hour",
            "mMinuteHand", "foregroundPaint"
    };
    private static volatile int result;

    public static void main(String[] args) {
        ThreadMXBean memory = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        if (!memory.isThreadAllocatedMemorySupported()) {
            throw new IllegalStateException("Thread allocation measurement unavailable");
        }
        memory.setThreadAllocatedMemoryEnabled(true);
        long thread = Thread.currentThread().threadId();
        int calls = 2_000_000;
        for (int i = 0; i < 5; i++) run(calls);
        double[] nanos = new double[9], bytes = new double[9];
        for (int i = 0; i < nanos.length; i++) {
            long allocated = memory.getThreadAllocatedBytes(thread);
            long start = System.nanoTime();
            run(calls);
            nanos[i] = (System.nanoTime() - start) / (double) calls;
            bytes[i] = (memory.getThreadAllocatedBytes(thread) - allocated) / (double) calls;
        }
        Arrays.sort(nanos);
        Arrays.sort(bytes);
        System.out.printf(Locale.ROOT, "median %.2f ns/call, %.2f allocated bytes/call; result=%d%n",
                nanos[4], bytes[4], result);
    }

    private static void run(int calls) {
        int matches = 0;
        for (int i = 0; i < calls; i++) {
            if (WidgetTint.isForegroundField(NAMES[i & 15])) matches++;
        }
        result = matches;
    }
}
