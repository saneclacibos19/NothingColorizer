package dev.astra.nothingaccenticons;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;

/** An isolated glyph layer: native paints/animation remain untouched, including on failure. */
final class LockscreenDraw {
    interface Draw { Object run() throws Throwable; }

    static Paint paint(int color) {
        Paint paint = new Paint();
        paint.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        return paint;
    }

    static Object draw(Canvas canvas, RectF bounds, Paint tint, Draw draw) throws Throwable {
        int saved = canvas.saveLayer(bounds, tint);
        try { return draw.run(); }
        finally { canvas.restoreToCount(saved); }
    }
}
