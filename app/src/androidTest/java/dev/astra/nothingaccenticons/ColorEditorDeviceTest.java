package dev.astra.nothingaccenticons;

import android.app.AlertDialog;
import android.app.Instrumentation;
import android.content.Intent;
import android.widget.EditText;
import android.widget.SeekBar;
import java.util.Map;

final class ColorEditorDeviceTest {
    static void run(Instrumentation instrument) throws Exception {
        MainActivity original = (MainActivity) instrument.startActivitySync(new Intent(instrument.getTargetContext(), MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        var draftField = MainActivity.class.getDeclaredField("draft"); draftField.setAccessible(true);
        MainActivity[] active = {original};
        try {
            onMain(instrument, () -> {
                Map<?, ?> before;
                try { before = Map.copyOf((Map<?, ?>) draftField.get(original)); }
                catch (IllegalAccessException error) { throw new AssertionError(error); }
                ColorEditor.show(original, "lock_clock", 0xff0077ff);
                original.getFragmentManager().executePendingTransactions();
                AlertDialog dialog = dialog(original);
                EditText hex = dialog.findViewById(R.id.color_hex);
                hex.setText("#ff0000");
                ((SeekBar) dialog.findViewById(R.id.color_hue)).setProgress(60);
                check(hex.getText().toString().equals("#ffff00"), "Hue changes sample to yellow");
                ((SeekBar) dialog.findViewById(R.id.color_saturation)).setProgress(0);
                check(hex.getText().toString().equals("#ffffff"), "Zero saturation");
                ((SeekBar) dialog.findViewById(R.id.color_value)).setProgress(0);
                check(hex.getText().toString().equals("#000000"), "Zero brightness");
                hex.setText("bad");
                check(!dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled(), "Invalid HEX cannot be accepted");
                hex.setText("#800077ff");
                check(!dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled(), "Do not truncate pasted ARGB into a different valid color");
                hex.setText("#0077ff");
                check(dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled(), "Valid HEX accepted");
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
                original.getFragmentManager().executePendingTransactions();
                try { check(before.equals(draftField.get(original)), "Cancel preserves draft exactly"); }
                catch (IllegalAccessException error) { throw new AssertionError(error); }
            });
            // Dialog button callbacks/dismissal are posted; reopen only after the first dialog is removed.
            instrument.waitForIdleSync();
            onMain(instrument, () -> {
                ColorEditor.show(original, "lock_clock", 0xff0077ff);
                original.getFragmentManager().executePendingTransactions();
                ((EditText) dialog(original).findViewById(R.id.color_hex)).setText("#00ff00");
            });
            var monitor = instrument.addMonitor(MainActivity.class.getName(), null, false);
            try {
                onMain(instrument, original::recreate);
                active[0] = (MainActivity) instrument.waitForMonitorWithTimeout(monitor, 5000);
                check(active[0] != null, "Editor Activity recreated");
            } finally { instrument.removeMonitor(monitor); }
            onMain(instrument, () -> {
                MainActivity recreated = active[0];
                recreated.getFragmentManager().executePendingTransactions();
                AlertDialog dialog = dialog(recreated);
                check(((EditText) dialog.findViewById(R.id.color_hex)).getText().toString().equals("#00ff00"), "Editor survives recreation");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            instrument.waitForIdleSync();
            onMain(instrument, () -> {
                try { check("#00ff00".equals(((Map<?, ?>) draftField.get(active[0])).get("lock_clock")), "Accept changes draft only"); }
                catch (IllegalAccessException error) { throw new AssertionError(error); }
            });
        } finally {
            instrument.runOnMainSync(() -> { if (active[0] != null) active[0].finish(); original.finish(); });
        }
    }
    private static AlertDialog dialog(MainActivity activity) {
        return (AlertDialog) ((ColorEditor) activity.getFragmentManager().findFragmentByTag(ColorEditor.TAG)).getDialog();
    }
    private static void onMain(Instrumentation instrument, Runnable action) {
        var failure = new java.util.concurrent.atomic.AtomicReference<Throwable>();
        instrument.runOnMainSync(() -> { try { action.run(); } catch (Throwable error) { failure.set(error); } });
        if (failure.get() != null) throw new AssertionError("Color editor UI", failure.get());
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
