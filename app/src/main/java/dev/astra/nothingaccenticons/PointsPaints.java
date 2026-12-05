package dev.astra.nothingaccenticons;

import android.graphics.Paint;
import java.lang.reflect.Field;

/** Cached circles retain these Paint references: change them only for this draw. */
final class PointsPaints {
    private final Field progress, track, progressColor;
    PointsPaints(Class<?> type) throws ReflectiveOperationException {
        progress = type.getDeclaredField("progressPaint");
        track = type.getDeclaredField("trackPaint");
        progressColor = type.getDeclaredField("progressColor");
        if (progress.getType() != Paint.class || track.getType() != Paint.class
                || progressColor.getType() != Integer.class) throw new NoSuchFieldException("Points paint contract changed");
        progress.setAccessible(true); track.setAccessible(true); progressColor.setAccessible(true);
    }
    interface Draw { Object run() throws Throwable; }

    Object draw(Object view, int accent, int brightness, int visibility, Draw draw) throws Throwable {
        Paint p = (Paint) progress.get(view), t = (Paint) track.get(view);
        if (p != null && p == t) return draw.run();
        Integer configured = (Integer) progressColor.get(view);
        int pc = p == null ? (configured == null ? 0xff191c1e : configured) : p.getColor();
        int tc = t == null ? 0 : t.getColor();
        try {
            if (p != null) p.setColor(PointsColors.active(pc, accent, brightness));
            if (t != null) t.setColor(PointsColors.track(tc, pc, accent, brightness, visibility));
            return draw.run();
        } finally {
            if (p != null) p.setColor(pc);
            if (t != null) t.setColor(tc);
        }
    }
}
