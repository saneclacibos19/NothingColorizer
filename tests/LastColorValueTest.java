package dev.astra.nothingaccenticons;

import java.util.concurrent.atomic.AtomicInteger;

public final class LastColorValueTest {
    public static void main(String[] args) throws InterruptedException {
        AtomicInteger calls = new AtomicInteger();
        LastColorValue<Object> filters = new LastColorValue<>(color -> {
            calls.incrementAndGet();
            return new Object();
        });
        Object first = filters.get(0);
        for (int frame = 0; frame < 10_000; frame++) {
            check(filters.get(0) == first, "Reuse the filter, not the first rendered frame");
        }
        check(calls.get() == 1, "A steady palette creates one filter across repeated ticks");
        Object second = filters.get(0xffd3ee83);
        check(second != first && calls.get() == 2, "A new palette replaces the filter");
        check(filters.get(0xffd3ee83) == second, "Updated palette is reused on later frames");
        check(filters.get(0) != first && calls.get() == 3, "Keep only the latest color, not an unbounded palette history");

        LastColorValue<Object> otherLayer = new LastColorValue<>(color -> new Object());
        check(otherLayer.get(0) != filters.get(0), "Independent owners do not share mutable filter state");

        AtomicInteger attempts = new AtomicInteger();
        LastColorValue<Object> retry = new LastColorValue<>(color -> {
            if (color == 2 && attempts.getAndIncrement() == 0) throw new IllegalStateException("test failure");
            return new Object();
        });
        Object valid = retry.get(1);
        try {
            retry.get(2);
            throw new AssertionError("Factory failures must propagate");
        } catch (IllegalStateException expected) { }
        check(retry.get(1) == valid, "Failure does not corrupt the previous value");
        check(retry.get(2) != valid, "A failed update can be retried");

        AtomicInteger concurrentCalls = new AtomicInteger();
        LastColorValue<Object> shared = new LastColorValue<>(color -> {
            concurrentCalls.incrementAndGet();
            return new Object();
        });
        Thread[] readers = new Thread[4];
        for (int i = 0; i < readers.length; i++) {
            readers[i] = new Thread(() -> {
                for (int frame = 0; frame < 10_000; frame++) shared.get(7);
            });
            readers[i].start();
        }
        for (Thread reader : readers) reader.join();
        check(concurrentCalls.get() == 1, "Concurrent reads cannot publish multiple replacement filters");
        System.out.println("LastColorValue: all checks passed; 10,000 steady ticks -> 1 factory call");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
