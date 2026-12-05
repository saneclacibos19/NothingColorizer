package dev.astra.nothingaccenticons;

import android.content.Context;
import android.widget.TextView;

final class LockscreenChargingDeviceTest {
    static void run(Context context) {
        TextView text = new TextView(context);
        text.setText("unchanged");
        text.setTextColor(0x80ffffff);
        if (!LockscreenChargingTint.apply(text, true, 0x80ffffff, 0xff0077ff)
                || text.getCurrentTextColor() != 0x800077ff) throw new AssertionError("Charging alpha/RGB");
        text.setTextColor(0xffffffff);
        if (LockscreenChargingTint.apply(text, false, 0xffffffff, 0xff0077ff)
                || text.getCurrentTextColor() != 0xffffffff) throw new AssertionError("Do not tint non-battery messages");
        if (LockscreenChargingTint.apply(text, true, 0xffff0000, 0xff0077ff)) throw new AssertionError("Preserve semantic warning red");
        if (!text.getText().toString().equals("unchanged")) throw new AssertionError("Never replace message text");
    }
}
