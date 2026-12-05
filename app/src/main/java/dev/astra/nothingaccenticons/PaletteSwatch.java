package dev.astra.nothingaccenticons;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

/** One fixed circular sample, or three source sectors; never a generated palette preview. */
final class PaletteSwatch extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PaletteSource source;
    private final boolean deleting;
    private int alpha = 255;
    private boolean selected;

    PaletteSwatch(PaletteSource source, boolean deleting) { this.source = source; this.deleting = deleting; }

    @Override public void draw(Canvas canvas) {
        int save = canvas.save();
        try {
            canvas.translate(getBounds().left, getBounds().top);
            canvas.scale(getBounds().width() / 64f, getBounds().height() / 64f);
            paint.setStyle(Paint.Style.FILL);
            if (source == null) {
                color(UiKit.SURFACE); canvas.drawCircle(32, 32, 28, paint);
                color(UiKit.TEXT); paint.setStrokeWidth(2.5f);
                canvas.drawLine(22, 32, 42, 32, paint); canvas.drawLine(32, 22, 32, 42, paint);
            } else {
                for (int i = 0; i < source.colors().size(); i++) {
                    color(source.colors().get(i));
                    canvas.drawArc(4, 4, 60, 60, -90 + i * 360f / source.colors().size(),
                            360f / source.colors().size(), true, paint);
                }
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1); color(0x66888888);
                canvas.drawCircle(32, 32, 28, paint); paint.setStyle(Paint.Style.FILL);
                if (selected) {
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2); color(UiKit.TEXT);
                    canvas.drawCircle(32, 32, 31, paint); paint.setStyle(Paint.Style.FILL);
                }
                if (deleting) {
                    color(0xffb3261e); canvas.drawCircle(53, 11, 10, paint);
                    color(0xffffffff); paint.setStrokeWidth(2);
                    canvas.drawLine(49, 7, 57, 15, paint); canvas.drawLine(57, 7, 49, 15, paint);
                }
            }
        } finally { canvas.restoreToCount(save); }
    }
    private void color(int value) { paint.setColor(value); paint.setAlpha(((value >>> 24) * alpha + 127) / 255); }
    @Override public boolean isStateful() { return true; }
    @Override protected boolean onStateChange(int[] states) {
        boolean next = false;
        for (int state : states) if (state == android.R.attr.state_selected) next = true;
        if (next == selected) return false;
        selected = next; invalidateSelf(); return true;
    }
    @Override public void setAlpha(int alpha) { this.alpha = Math.max(0, Math.min(255, alpha)); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
