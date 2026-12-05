package dev.astra.nothingaccenticons;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

final class NativePaletteGuardTest {
    private static final class Controller { private boolean monet; }

    public static void main(String[] args) throws Throwable {
        var field = Controller.class.getDeclaredField("monet"); field.setAccessible(true);
        NativePaletteGuard guard = new NativePaletteGuard(field);
        Controller controller = new Controller();
        check(guard.evaluate(controller, () -> true, () -> controller.monet).equals(true), "Managed callback sees Monet enabled");
        check(!controller.monet, "Native flag restored");
        check(guard.evaluate(controller, () -> false, () -> controller.monet).equals(true), "One last managed evaluation on leaving managed mode");
        check(guard.evaluate(controller, () -> false, () -> controller.monet).equals(false), "Later stock evaluation stays stock");
        Controller other = new Controller();
        guard.evaluate(controller, () -> true, () -> null);
        check(guard.evaluate(other, () -> false, () -> other.monet).equals(false), "Managed history belongs to its controller");
        try { guard.evaluate(controller, () -> true, () -> { throw new IllegalStateException("native failure"); }); }
        catch (IllegalStateException expected) { }
        check(!controller.monet, "Exception restores native flag");
        controller.monet = true;
        guard.evaluate(controller, () -> true, () -> null);
        check(controller.monet, "Already-enabled native Monet not disabled");
        controller.monet = false;

        var firstEntered = new CountDownLatch(1); var secondAttempt = new CountDownLatch(1);
        var secondEntered = new CountDownLatch(1); var releaseFirst = new CountDownLatch(1); var releaseSecond = new CountDownLatch(1);
        var workers = Executors.newFixedThreadPool(2);
        try {
            var first = workers.submit(() -> {
                try {
                    guard.evaluate(controller, () -> true, () -> {
                        firstEntered.countDown(); check(releaseFirst.await(3, TimeUnit.SECONDS), "First callback released");
                        check(controller.monet, "Flag remains enabled throughout first callback"); return null;
                    });
                } catch (Throwable error) { throw new AssertionError(error); }
            });
            check(firstEntered.await(3, TimeUnit.SECONDS), "First callback entered");
            var second = workers.submit(() -> {
                secondAttempt.countDown();
                try {
                    guard.evaluate(controller, () -> true, () -> {
                        secondEntered.countDown(); check(releaseSecond.await(3, TimeUnit.SECONDS), "Second callback released");
                        check(controller.monet, "First finally cannot clear flag during second callback"); return null;
                    });
                } catch (Throwable error) { throw new AssertionError(error); }
            });
            check(secondAttempt.await(3, TimeUnit.SECONDS), "Second callback attempted");
            boolean overlapped = secondEntered.await(150, TimeUnit.MILLISECONDS);
            releaseFirst.countDown(); first.get(3, TimeUnit.SECONDS);
            check(secondEntered.await(3, TimeUnit.SECONDS), "Second callback enters after first");
            check(controller.monet, "First finally cannot clear the flag inside a concurrent second evaluation");
            releaseSecond.countDown(); second.get(3, TimeUnit.SECONDS);
            check(!overlapped, "Concurrent native evaluations must not overlap");
            check(!controller.monet, "Concurrent callbacks restore exact original flag");
        } finally {
            releaseFirst.countDown(); releaseSecond.countDown(); workers.shutdownNow();
            check(workers.awaitTermination(3, TimeUnit.SECONDS), "Test workers stopped");
        }
        System.out.println("NativePaletteGuard: managed/stock, controller isolation, exceptions and deterministic concurrent scopes passed");
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
