package dev.astra.nothingaccenticons;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

final class PointsPaintsDeviceTest {
    static final class Dots {
        private Paint progressPaint = new Paint(), trackPaint = new Paint();
        private Integer progressColor = 0xffeeeeee;
    }
    static void run() throws Throwable {
        Dots dots = new Dots();
        dots.progressPaint.setColor(0x99eeeeee); dots.trackPaint.setColor(0x55404040);
        Paint cachedProgress = dots.progressPaint, cachedTrack = dots.trackPaint;
        Paint warning = new Paint(); warning.setColor(0xffd71921);
        PointsPaints paints = new PointsPaints(Dots.class);
        Bitmap bitmap = Bitmap.createBitmap(12, 4, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        try {
            for (int i = 0; i < 1000; i++) {
                bitmap.eraseColor(0);
                paints.draw(dots, 0xffb8d95a, 120, 60, () -> {
                    check(cachedProgress.getColor() == PointsColors.active(0x99eeeeee, 0xffb8d95a, 120), "Cached progress reference updated");
                    check(cachedTrack.getColor() == PointsColors.track(0x55404040, 0x99eeeeee, 0xffb8d95a, 120, 60), "Cached track reference updated");
                    canvas.drawRect(0, 0, 4, 4, cachedProgress);
                    canvas.drawRect(4, 0, 8, 4, cachedTrack);
                    canvas.drawRect(8, 0, 12, 4, warning);
                    return null;
                });
                check(cachedProgress.getColor() == 0x99eeeeee && cachedTrack.getColor() == 0x55404040, "No accumulated brightness or alpha");
                check(bitmap.getPixel(1, 1) >>> 24 == 0x99 && bitmap.getPixel(5, 1) >>> 24 == 0x55, "Rendered alpha preserved");
            }
            check(bitmap.getPixel(9, 1) == 0xffd71921, "Actual warning pixel unchanged");
            check(bitmap.getPixel(1, 1) != bitmap.getPixel(5, 1), "Rendered active and inactive pixels differ");
            try {
                paints.draw(dots, 0xff123456, 50, 60, () -> { throw new IllegalStateException("draw failed"); });
                throw new AssertionError("Expected draw failure");
            } catch (IllegalStateException expected) { }
            check(cachedProgress.getColor() == 0x99eeeeee && cachedTrack.getColor() == 0x55404040, "Restore even on failed draw");
            dots.progressPaint.setColor(0xff221919);
            dots.trackPaint.setColor(0xffc5c7c9);
            for (int brightness : new int[]{50, 100, 150}) {
                bitmap.eraseColor(0);
                paints.draw(dots, 0xff524343, brightness, 60, () -> {
                    canvas.drawRect(0, 0, 4, 4, cachedProgress);
                    canvas.drawRect(4, 0, 8, 4, cachedTrack);
                    return null;
                });
                check(bitmap.getPixel(1, 1) == PointsColors.active(0xff221919, 0xff524343, brightness),
                        "Native day progress uses the selected foreground in actual pixels");
                check(bitmap.getPixel(1, 1) != bitmap.getPixel(5, 1), "Day roles remain distinct");
                check(cachedProgress.getColor() == 0xff221919 && cachedTrack.getColor() == 0xffc5c7c9,
                        "Day paints restored after each draw");
            }
            dots.progressPaint.setColor(0x99eeeeee);
            dots.trackPaint.setColor(0x55404040);
            dots.progressPaint = null;
            paints.draw(dots, 0xffb8d95a, 100, 60, () -> {
                check(cachedTrack.getColor() != 0x55404040, "Zero usage still adjusts track without progress paint");
                return null;
            });
            check(cachedTrack.getColor() == 0x55404040, "Zero usage restored");
            dots.trackPaint = null;
            paints.draw(dots, 0xffb8d95a, 100, 60, () -> null);
        } finally { bitmap.recycle(); }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
