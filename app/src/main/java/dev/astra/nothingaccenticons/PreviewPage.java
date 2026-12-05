package dev.astra.nothingaccenticons;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * One fixed, nonpersonal mockup drawn from shared roles. No timers, no user data,
 * no app/launcher/notification reads; Paint and geometry are reused.
 */
final class PreviewPage extends View {
    enum Kind { HOME, LOCK, SHADE, APP }

    private final Kind kind;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();
    private PaletteRoles roles;
    private ColorSettings settings;
    private boolean night;
    private android.graphics.Shader homeShader, photoShader;
    private int shaderWidth, shaderHeight, shaderKey;

    PreviewPage(Context context, Kind kind) {
        super(context);
        this.kind = kind;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setContentDescription(switch (kind) {
            case HOME -> "Предпросмотр рабочего стола";
            case LOCK -> "Предпросмотр экрана блокировки";
            case SHADE -> "Предпросмотр шторки";
            case APP -> "Предпросмотр приложения";
        });
    }

    void update(PaletteRoles roles, ColorSettings settings, boolean night) {
        this.roles = roles; this.settings = settings; this.night = night; invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (roles == null) return;
        float density = getResources().getDisplayMetrics().density;
        float width = getWidth() / density, height = getHeight() / density;
        canvas.save(); canvas.scale(density, density);
        try {
            switch (kind) {
                case HOME -> home(canvas, width, height);
                case LOCK -> lock(canvas, width, height);
                case SHADE -> shade(canvas, width, height);
                case APP -> app(canvas, width, height);
            }
        } finally { canvas.restore(); }
    }

    private int role(PaletteRoles.Role role) { return roles.color(role, night); }

    private int group(ColorSettings.Group group, int fallback) {
        return settings == null || !settings.enabled(group) ? fallback : settings.color(group, fallback);
    }

    private void home(Canvas canvas, float w, float h) {
        // Fixed abstract wallpaper gradient; never the owner's photo. Shaders are cached per size.
        int key = (((role(PaletteRoles.Role.PRIMARY_CONTAINER) * 31 + role(PaletteRoles.Role.SURFACE)) * 31
                + role(PaletteRoles.Role.TERTIARY_CONTAINER)) * 31 + role(PaletteRoles.Role.PRIMARY)) * 31
                + role(PaletteRoles.Role.SECONDARY);
        if (homeShader == null || shaderWidth != (int) w || shaderHeight != (int) h || shaderKey != key) {
            homeShader = new android.graphics.LinearGradient(0, 0, w, h,
                    new int[]{role(PaletteRoles.Role.PRIMARY_CONTAINER), role(PaletteRoles.Role.SURFACE),
                            role(PaletteRoles.Role.TERTIARY_CONTAINER)}, null,
                    android.graphics.Shader.TileMode.CLAMP);
            photoShader = new android.graphics.LinearGradient(176, 196, 326, 346,
                    new int[]{role(PaletteRoles.Role.TERTIARY), role(PaletteRoles.Role.PRIMARY),
                            role(PaletteRoles.Role.SECONDARY)}, null, android.graphics.Shader.TileMode.CLAMP);
            shaderWidth = (int) w; shaderHeight = (int) h; shaderKey = key;
        }
        paint.setShader(homeShader);
        canvas.drawRoundRect(0, 0, w, h, 22, 22, paint);
        paint.setShader(null);
        int surface = role(PaletteRoles.Role.SURFACE);
        int ink = group(ColorSettings.Group.ICONS, role(PaletteRoles.Role.PRIMARY));
        // Status bar: fixed time, signal, wifi and battery shapes.
        text(canvas, "09:41", 16, 22, 12, group(ColorSettings.Group.STATUS, role(PaletteRoles.Role.ON_SURFACE)), false);
        int status = group(ColorSettings.Group.STATUS, role(PaletteRoles.Role.ON_SURFACE));
        bars(canvas, w - 84, 16, status);
        wifi(canvas, w - 58, 20, status);
        battery(canvas, w - 34, 15, group(ColorSettings.Group.BATTERY, status));
        // Large clock widget.
        card(canvas, 16, 34, 150, 150, surface, 28);
        text(canvas, "15", 34, 146, 92, group(ColorSettings.Group.WIDGETS,
                role(PaletteRoles.Role.PRIMARY)), true);
        // Four round app icons, Nothing-style line glyphs.
        roundIcon(canvas, 176, 34, 62, surface, ink, 0);
        roundIcon(canvas, 250, 34, 62, surface, ink, 1);
        roundIcon(canvas, 176, 108, 62, surface, ink, 2);
        roundIcon(canvas, 250, 108, 62, surface, ink, 3);
        // Notification dot on the app icon; its color is a separate setting.
        dot(canvas, 306, 40, 7, group(ColorSettings.Group.NOTIFICATION_DOT,
                role(PaletteRoles.Role.TERTIARY)));
        // Two more icons and a fixed abstract tile instead of a personal photo.
        roundIcon(canvas, 16, 196, 62, surface, ink, 4);
        roundIcon(canvas, 90, 196, 62, surface, ink, 5);
        photoTile(canvas, 176, 196, 150, 150);
        // Weather widget with a dot-matrix cloud.
        card(canvas, 16, 280, 150, 110, surface, 28);
        int widget = group(ColorSettings.Group.WIDGETS, role(PaletteRoles.Role.ON_SURFACE));
        text(canvas, "21°", 34, 322, 30, widget, true);
        dotCloud(canvas, 40, 344, group(ColorSettings.Group.WIDGETS,
                role(PaletteRoles.Role.PRIMARY)));
        text(canvas, "Погода", 34, 380, 12, role(PaletteRoles.Role.ON_SURFACE_VARIANT), false);
        // Fixed bottom dock.
        card(canvas, 16, h - 62, w - 32, 50, surface, 25);
        for (int i = 0; i < 4; i++) {
            roundIcon(canvas, 34 + i * 74, h - 58, 42, 0, ink, i);
        }
    }

    private void roundIcon(Canvas canvas, float x, float y, float size, int fill, int ink, int glyphIndex) {
        paint.setColor(fill); canvas.drawCircle(x + size / 2, y + size / 2, size / 2, paint);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.6f); paint.setColor(ink);
        float cx = x + size / 2, cy = y + size / 2, r = size * 0.22f;
        switch (glyphIndex % 8) {
            case 0 -> { canvas.drawCircle(cx, cy, r, paint); canvas.drawLine(cx - r, cy, cx + r, cy, paint); }
            case 1 -> { rect.set(cx - r, cy - r, cx + r, cy + r); canvas.drawRoundRect(rect, 3, 3, paint); }
            case 2 -> { canvas.drawCircle(cx, cy, r, paint); canvas.drawLine(cx, cy - r, cx, cy + r, paint); }
            case 3 -> { path.reset(); path.moveTo(cx, cy - r); path.lineTo(cx + r, cy + r); path.lineTo(cx - r, cy + r); path.close(); canvas.drawPath(path, paint); }
            case 4 -> { canvas.drawCircle(cx, cy, r, paint); canvas.drawArc(cx - r, cy - r, cx + r, cy + r, 30, 120, false, paint); }
            case 5 -> { rect.set(cx - r, cy - r * 0.7f, cx + r, cy + r * 0.7f); canvas.drawRoundRect(rect, 4, 4, paint); }
            case 6 -> { canvas.drawCircle(cx, cy, r, paint); canvas.drawCircle(cx, cy, r * 0.4f, paint); }
            default -> { canvas.drawLine(cx - r, cy + r, cx + r, cy - r, paint); canvas.drawCircle(cx, cy, r * 0.5f, paint); }
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private void photoTile(Canvas canvas, float x, float y, float w, float h) {
        paint.setShader(photoShader);
        rect.set(x, y, x + w, y + h); canvas.drawRoundRect(rect, 24, 24, paint);
        paint.setShader(null);
        paint.setColor(role(PaletteRoles.Role.SURFACE));
        paint.setAlpha(60);
        canvas.drawCircle(x + w * 0.65f, y + h * 0.35f, w * 0.22f, paint);
        paint.setAlpha(255);
    }

    private void dotCloud(Canvas canvas, float x, float y, int color) {
        paint.setColor(color);
        float step = 5.2f;
        int[][] shape = {
                {0, 2}, {1, 1}, {2, 1}, {3, 1}, {4, 2},
                {0, 3}, {1, 3}, {2, 3}, {3, 3}, {4, 3},
                {1, 4}, {2, 4}, {3, 4}
        };
        for (int[] dot : shape) canvas.drawCircle(x + dot[0] * step, y + dot[1] * step, 1.7f, paint);
    }

    private void lock(Canvas canvas, float w, float h) {
        background(canvas, w, h, role(PaletteRoles.Role.SURFACE));
        text(canvas, "16:08", w / 2, 92, 58, group(ColorSettings.Group.LOCK_CLOCK,
                role(PaletteRoles.Role.PRIMARY)), true, Paint.Align.CENTER);
        text(canvas, "Пн, 16 ноября", w / 2, 116, 13, group(ColorSettings.Group.LOCK_DATE,
                role(PaletteRoles.Role.ON_SURFACE_VARIANT)), false, Paint.Align.CENTER);
        // Alarm and charging rows use their own roles.
        int alarm = group(ColorSettings.Group.LOCK_ALARM, role(PaletteRoles.Role.SECONDARY));
        card(canvas, 30, 140, w - 60, 30, role(PaletteRoles.Role.SURFACE_VARIANT), 15);
        dot(canvas, 46, 155, 4, alarm);
        text(canvas, "Будильник · 7:00", 58, 159, 11, alarm, false);
        int charging = group(ColorSettings.Group.LOCK_CHARGING, role(PaletteRoles.Role.TERTIARY));
        text(canvas, "Быстрая зарядка · 82%", w / 2, 190, 11, charging, false, Paint.Align.CENTER);
        // Decorative fingerprint, not a charging ring.
        fingerprint(canvas, w / 2, 262, 34, role(PaletteRoles.Role.OUTLINE));
        // Two demo notifications.
        notification(canvas, 24, h - 96, w - 48, "Сообщение", "Демонстрационное уведомление");
        notification(canvas, 24, h - 52, w - 48, "Обновление", "Фиксированный пример");
    }

    private void shade(Canvas canvas, float w, float h) {
        background(canvas, w, h, role(PaletteRoles.Role.SURFACE));
        int onSurface = role(PaletteRoles.Role.ON_SURFACE);
        text(canvas, "16:08", 18, 26, 13, onSurface, true);
        text(canvas, "Пн, 16 ноября", 18, 42, 10, role(PaletteRoles.Role.ON_SURFACE_VARIANT), false);
        int header = group(ColorSettings.Group.HEADER, onSurface);
        dot(canvas, w - 62, 22, 8, header);
        dot(canvas, w - 34, 22, 8, header);
        // Four large tiles with explicit on/off states.
        float size = (w - 32 - 12) / 2f;
        String[] labels = {"Wi-Fi", "Bluetooth", "Фонарик", "Звук"};
        boolean[] active = {true, false, false, true};
        for (int i = 0; i < 4; i++) {
            float x = 16 + (i % 2) * (size + 12), y = 56 + (i / 2) * (size + 12);
            int fill = active[i] ? group(ColorSettings.Group.QS, role(PaletteRoles.Role.PRIMARY_CONTAINER))
                    : role(PaletteRoles.Role.SURFACE_VARIANT);
            int ink = active[i] ? role(PaletteRoles.Role.ON_PRIMARY_CONTAINER) : role(PaletteRoles.Role.ON_SURFACE_VARIANT);
            card(canvas, x, y, size, size, fill, 18);
            glyph(canvas, x + 22, y + 24, 9, ink, i);
            text(canvas, labels[i], x + 14, y + size - 14, 11, ink, false);
        }
        // Brightness slider.
        float y = 56 + 2 * size + 24 + 12;
        card(canvas, 16, y, w - 32, 6, role(PaletteRoles.Role.SURFACE_VARIANT), 3);
        card(canvas, 16, y, (w - 32) * 0.6f, 6, group(ColorSettings.Group.BRIGHTNESS,
                role(PaletteRoles.Role.PRIMARY)), 3);
        // Demo notifications, fixed content.
        notification(canvas, 16, y + 20, w - 32, "Сообщение", "Короткий демонстрационный текст");
        notification(canvas, 16, y + 64, w - 32, "Обновление", "Фиксированный пример");
    }

    private void app(Canvas canvas, float w, float h) {
        background(canvas, w, h, role(PaletteRoles.Role.SURFACE));
        int onSurface = role(PaletteRoles.Role.ON_SURFACE);
        text(canvas, "Приложение", 20, 34, 20, onSurface, true);
        text(canvas, "Фиксированный экран, не реальное приложение", 20, 52, 10,
                role(PaletteRoles.Role.ON_SURFACE_VARIANT), false);
        card(canvas, 20, 68, w - 40, 96, role(PaletteRoles.Role.SURFACE_VARIANT), 18);
        text(canvas, "Карточка", 34, 92, 13, onSurface, true);
        text(canvas, "Текст и поверхности следуют общей палитре.", 34, 112, 10,
                role(PaletteRoles.Role.ON_SURFACE_VARIANT), false);
        card(canvas, 34, 126, 96, 28, role(PaletteRoles.Role.PRIMARY), 14);
        text(canvas, "Кнопка", 82, 144, 11, role(PaletteRoles.Role.ON_PRIMARY), true, Paint.Align.CENTER);
        // Switches: one on, one off.
        switchRow(canvas, 20, 184, w - 40, "Включено", true);
        switchRow(canvas, 20, 224, w - 40, "Выключено", false);
        card(canvas, 20, 272, w - 40, 54, role(PaletteRoles.Role.SECONDARY_CONTAINER), 16);
        text(canvas, "Вторичный контейнер", 34, 296, 12,
                role(PaletteRoles.Role.ON_SECONDARY_CONTAINER), true);
        text(canvas, "Ошибка: самостоятельная роль", 20, h - 18, 10, role(PaletteRoles.Role.ERROR), false);
    }

    private void switchRow(Canvas canvas, float x, float y, float w, String label, boolean on) {
        text(canvas, label, x, y + 16, 12, role(PaletteRoles.Role.ON_SURFACE), false);
        card(canvas, x + w - 46, y + 4, 42, 22, on ? role(PaletteRoles.Role.PRIMARY)
                : role(PaletteRoles.Role.SURFACE_VARIANT), 11);
        dot(canvas, on ? x + w - 15 : x + w - 35, y + 15, 8, on
                ? role(PaletteRoles.Role.ON_PRIMARY) : role(PaletteRoles.Role.OUTLINE));
    }

    private void notification(Canvas canvas, float x, float y, float w, String title, String body) {
        card(canvas, x, y, w, 40, role(PaletteRoles.Role.SURFACE_VARIANT), 14);
        dot(canvas, x + 20, y + 20, 8, role(PaletteRoles.Role.SECONDARY));
        text(canvas, title, x + 36, y + 17, 10, role(PaletteRoles.Role.ON_SURFACE), true);
        text(canvas, body, x + 36, y + 30, 9, role(PaletteRoles.Role.ON_SURFACE_VARIANT), false);
    }

    private void background(Canvas canvas, float w, float h, int color) {
        paint.setColor(color); canvas.drawRoundRect(0, 0, w, h, 22, 22, paint);
    }

    private void card(Canvas canvas, float x, float y, float w, float h, int color, float radius) {
        paint.setColor(color); rect.set(x, y, x + w, y + h); canvas.drawRoundRect(rect, radius, radius, paint);
    }

    private void dot(Canvas canvas, float x, float y, float radius, int color) {
        paint.setColor(color); canvas.drawCircle(x, y, radius, paint);
    }

    private void text(Canvas canvas, String value, float x, float y, float size, int color, boolean bold) {
        text(canvas, value, x, y, size, color, bold, Paint.Align.LEFT);
    }

    private void text(Canvas canvas, String value, float x, float y, float size, int color, boolean bold, Paint.Align align) {
        textPaint.setColor(color); textPaint.setTextSize(size); textPaint.setTextAlign(align);
        textPaint.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        canvas.drawText(value, x, y, textPaint);
    }

    private void bars(Canvas canvas, float x, float y, int color) {
        paint.setColor(color);
        for (int i = 0; i < 4; i++) canvas.drawRect(x + i * 5, y + 8 - i * 2, x + i * 5 + 3, y + 8, paint);
    }

    private void wifi(Canvas canvas, float x, float y, int color) {
        paint.setColor(color); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.6f);
        for (int i = 0; i < 3; i++) canvas.drawArc(x - 8 + i * 2, y - 6 + i * 2, x + 8 - i * 2, y + 10 - i * 2, 200, 140, false, paint);
        paint.setStyle(Paint.Style.FILL); canvas.drawCircle(x, y + 3, 1.6f, paint);
    }

    private void battery(Canvas canvas, float x, float y, int color) {
        paint.setColor(color); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.4f);
        rect.set(x, y, x + 20, y + 11); canvas.drawRoundRect(rect, 2, 2, paint);
        paint.setStyle(Paint.Style.FILL); canvas.drawRect(x + 21, y + 3, x + 23, y + 8, paint);
        canvas.drawRect(x + 2, y + 2, x + 15, y + 9, paint);
    }

    private void glyph(Canvas canvas, float cx, float cy, float radius, int color, int index) {
        paint.setColor(color); paint.setStyle(Paint.Style.FILL);
        switch (index % 4) {
            case 0 -> canvas.drawCircle(cx, cy, radius, paint);
            case 1 -> { rect.set(cx - radius, cy - radius, cx + radius, cy + radius); canvas.drawRoundRect(rect, 3, 3, paint); }
            case 2 -> {
                path.reset(); path.moveTo(cx, cy - radius); path.lineTo(cx + radius, cy + radius);
                path.lineTo(cx - radius, cy + radius); path.close(); canvas.drawPath(path, paint);
            }
            default -> {
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3);
                canvas.drawCircle(cx, cy, radius * 0.8f, paint); paint.setStyle(Paint.Style.FILL);
            }
        }
    }

    private void fingerprint(Canvas canvas, float cx, float cy, float radius, int color) {
        paint.setColor(color); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.4f);
        for (int i = 0; i < 4; i++) {
            float r = radius - i * 7;
            canvas.drawArc(cx - r, cy - r, cx + r, cy + r, 200, 140, false, paint);
        }
        canvas.drawLine(cx, cy + 2, cx, cy + radius * 0.5f, paint);
        paint.setStyle(Paint.Style.FILL);
    }
}
