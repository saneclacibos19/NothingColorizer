package dev.astra.nothingaccenticons;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

final class LogoDeviceTest {
    static void run(Context context) throws Exception {
        Drawable icon = context.getPackageManager().getApplicationIcon(context.getPackageName());
        if (!(icon instanceof AdaptiveIconDrawable adaptive)) throw new AssertionError("Adaptive launcher icon missing");
        Bitmap bitmap = Bitmap.createBitmap(108, 108, Bitmap.Config.ARGB_8888);
        try {
            Drawable foreground = adaptive.getForeground();
            foreground.setBounds(0, 0, 108, 108);
            foreground.draw(new Canvas(bitmap));
            check(bitmap.getPixel(54, 54) == 0xffe65b50, "Coral accent");
            check(bitmap.getPixel(38, 34) == 0xfff5f5f5, "White dot");
            check(bitmap.getPixel(10, 10) == 0, "Transparent safe margin");
            int[] original = new int[108 * 108];
            bitmap.getPixels(original, 0, 108, 0, 0, 108, 108);
            Drawable monochrome = adaptive.getMonochrome();
            check(monochrome != null, "Themed icon layer");
            bitmap.eraseColor(0);
            monochrome.mutate().setTint(0xff0077ff);
            monochrome.setBounds(0, 0, 108, 108);
            monochrome.draw(new Canvas(bitmap));
            check(bitmap.getPixel(54, 54) == 0xff0077ff, "Central dot survives themed tint");
            for (int y = 0; y < 108; y++) for (int x = 0; x < 108; x++) {
                check((original[y * 108 + x] >>> 24) == (bitmap.getPixel(x, y) >>> 24), "Themed geometry unchanged");
            }
            bitmap.eraseColor(0);
            adaptive.setBounds(0, 0, 108, 108);
            adaptive.draw(new Canvas(bitmap));
            check((bitmap.getPixel(54, 54) >>> 24) == 255, "Adaptive mask retains center");
        } finally { bitmap.recycle(); }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
