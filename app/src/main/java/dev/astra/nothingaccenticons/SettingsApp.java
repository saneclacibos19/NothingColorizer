package dev.astra.nothingaccenticons;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;
import java.util.concurrent.Callable;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SettingsApp extends Application {
    private volatile XposedService service;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(0, 1, 3, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>());
    final AtomicBoolean busy = new AtomicBoolean();
    Runnable listener;
    String result;

    @Override public void onCreate() {
        super.onCreate();
        result = getString(R.string.status_choose);
        XposedServiceHelper.registerListener(new XposedServiceHelper.OnServiceListener() {
            @Override public void onServiceBind(XposedService connected) {
                service = connected;
                notifyUi();
            }
            @Override public void onServiceDied(XposedService disconnected) {
                if (service == disconnected) service = null;
                notifyUi();
            }
        });
    }

    boolean connected() { return service != null; }
    SharedPreferences remote() {
        return preferences("colors");
    }
    SharedPreferences commands() { return preferences("apply_commands"); }
    private SharedPreferences preferences(String group) {
        XposedService current = service;
        if (current == null) throw new IllegalStateException(getString(R.string.error_no_connection));
        return current.getRemotePreferences(group);
    }

    void execute(Callable<String> action) {
        if (!busy.compareAndSet(false, true)) return;
        notifyUi();
        worker.execute(() -> {
            String message;
            try { message = action.call(); }
            catch (Exception error) { message = getString(R.string.error_prefix, String.valueOf(error.getMessage())); }
            String finished = message;
            main.post(() -> {
                result = finished;
                busy.set(false);
                if (listener != null) listener.run();
            });
        });
    }

    /** UI queries and app-private files share the I/O queue but must not drop when an apply is busy. */
    <T> void query(Callable<T> action, java.util.function.Consumer<T> success,
                   java.util.function.Consumer<Exception> failure) {
        worker.execute(() -> {
            try {
                T value = action.call();
                main.post(() -> success.accept(value));
            } catch (Exception error) { main.post(() -> failure.accept(error)); }
        });
    }

    private void notifyUi() { main.post(() -> { if (listener != null) listener.run(); }); }
}
