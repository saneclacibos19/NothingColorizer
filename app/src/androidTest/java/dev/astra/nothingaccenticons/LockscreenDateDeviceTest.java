package dev.astra.nothingaccenticons;

import android.content.Context;
import android.net.Uri;
import android.widget.LinearLayout;
import android.widget.TextView;

final class LockscreenDateDeviceTest {
    static void run(Context context) {
        LinearLayout row = new LinearLayout(context);
        TextView date = text(context, "content://com.android.systemui.keyguard/date", 0x80ffffff);
        TextView alarm = text(context, "content://com.android.systemui.keyguard/alarm", 0xffffffff);
        TextView otherDate = text(context, "content://other/date", 0xffffffff);
        TextView untagged = text(context, null, 0xffffffff);
        row.addView(alarm); row.addView(date); row.addView(otherDate); row.addView(untagged);
        check(LockscreenDateTint.apply(row, 0x80ffffff, 0xff0077ff, 0xff0055aa) == 1, "Only exact date URI");
        check(date.getCurrentTextColor() == 0x800077ff, "Date RGB changes, native alpha preserved");
        LockscreenDateTint.apply(row, 0x80ffffff, 0xff0077ff, 0xff0055aa);
        check(date.getCurrentTextColor() == 0x800077ff, "Repeated refresh uses native tone, not our previous tint");
        check(alarm.getCurrentTextColor() == 0xffffffff && otherDate.getCurrentTextColor() == 0xffffffff
                && untagged.getCurrentTextColor() == 0xffffffff, "Other rows unchanged");
        row.removeView(date); row.addView(date, 0);
        date.setTextColor(0xff000000);
        check(LockscreenDateTint.apply(row, 0xff000000, 0xffaabbcc, 0xff334455) == 1, "Position independent");
        check(date.getCurrentTextColor() == 0xff334455, "Dark native text takes dark tone");
        date.setTag(Uri.parse("content://com.android.systemui.keyguard/date/extra"));
        check(LockscreenDateTint.apply(row, 0xffffffff, 1, 2) == 0, "No prefix matching");
        date.setTag(Uri.parse("content://com.android.systemui.keyguard/date"));
        date.setTextColor(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_pressed}, new int[]{}}, new int[]{0xff123456, 0xffabcdef}));
        check(LockscreenDateTint.apply(row, 0xffffffff, 1, 2) == 0 && date.getTextColors().isStateful(),
                "Do not flatten a future stateful date style");
        android.graphics.drawable.ColorDrawable icon = new android.graphics.drawable.ColorDrawable(0xffffffff);
        icon.setBounds(0, 0, 4, 4);
        android.text.SpannableString label = new android.text.SpannableString(" 08:00");
        label.setSpan(new android.text.style.ImageSpan(icon), 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        alarm.setText(label);
        check(LockscreenDateTint.applyAlarm(row, 0xffffffff, 0xff0077ff, 0xff0055aa) == 1, "Exact alarm URI");
        check(alarm.getCurrentTextColor() == 0xff0077ff && otherDate.getCurrentTextColor() == 0xffffffff,
                "Only alarm text recolored");
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888);
        try {
            icon.draw(new android.graphics.Canvas(bitmap));
            check(bitmap.getPixel(1, 1) == 0xff0077ff, "Alarm ImageSpan icon recolored too");
        } finally { bitmap.recycle(); }
    }

    private static TextView text(Context context, String tag, int color) {
        TextView text = new TextView(context);
        if (tag != null) text.setTag(Uri.parse(tag));
        text.setTextColor(color);
        return text;
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
