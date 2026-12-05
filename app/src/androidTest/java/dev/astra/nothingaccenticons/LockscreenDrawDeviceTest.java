package dev.astra.nothingaccenticons;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

final class LockscreenDrawDeviceTest {
    static void run() throws Throwable {
        Bitmap bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        try {
            Canvas canvas = new Canvas(bitmap);
            Paint nativePaint = new Paint();
            Paint tint = LockscreenDraw.paint(0xff0077ff);
            int saves = canvas.getSaveCount();
            LockscreenDraw.draw(canvas, new RectF(0, 0, 16, 16), tint, () -> {
                nativePaint.setColor(0xffffffff);
                canvas.drawRect(0, 0, 8, 8, nativePaint);
                nativePaint.setColor(0x80000000);
                canvas.drawRect(8, 0, 16, 8, nativePaint);
                return null;
            });
            check(bitmap.getPixel(2, 2) == 0xff0077ff, "Native white becomes custom RGB");
            int faded = bitmap.getPixel(12, 2);
            check((faded >>> 24) == 128 && Math.abs(((faded >> 8) & 255) - 119) <= 1
                    && (faded & 255) == 255, "Native black recolored, alpha retained");
            check(bitmap.getPixel(2, 12) == 0 && canvas.getSaveCount() == saves, "Transparent pixels and canvas preserved");
            check(nativePaint.getColor() == 0x80000000 && nativePaint.getColorFilter() == null, "Native Paint not modified");
            try {
                LockscreenDraw.draw(canvas, new RectF(0, 0, 16, 16), tint, () -> {
                    canvas.save();
                    throw new IllegalStateException("test");
                });
                throw new AssertionError("Exception swallowed");
            } catch (IllegalStateException expected) {
                check(canvas.getSaveCount() == saves, "Exception restores canvas, including nested saves");
            }
        } finally { bitmap.recycle(); }
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
