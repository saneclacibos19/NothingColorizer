package dev.astra.nothingaccenticons;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;

/**
 * Scope the temporary native flag and the final evaluation when leaving managed mode.
 * Evaluations for the same controller are serialized: a concurrent event must not observe
 * the flag while another evaluation's finally is about to restore it. Reentrant so a native
 * callback that re-enters the same controller does not deadlock.
 */
final class NativePaletteGuard {
    interface Action { Object run() throws Throwable; }
    private final Field enabled;
    private final Map<Object, Boolean> managedBefore = Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Object, ReentrantLock> locks = Collections.synchronizedMap(new WeakHashMap<>());

    NativePaletteGuard(Field enabled) { this.enabled = enabled; }

    Object evaluate(Object controller, BooleanSupplier managed, Action action) throws Throwable {
        ReentrantLock lock;
        synchronized (locks) { lock = locks.computeIfAbsent(controller, ignored -> new ReentrantLock()); }
        lock.lock();
        try {
            boolean current = managed.getAsBoolean();
            boolean handle = current || Boolean.TRUE.equals(managedBefore.get(controller));
            if (current) managedBefore.put(controller, true);
            else managedBefore.remove(controller);
            if (!handle) return action.run();
            boolean original = enabled.getBoolean(controller);
            enabled.setBoolean(controller, true);
            try { return action.run(); }
            finally { enabled.setBoolean(controller, original); }
        } finally { lock.unlock(); }
    }
}
