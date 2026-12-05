package dev.astra.nothingaccenticons;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Four fixed pages drawn only from roles; deterministic, theme-aware and override-aware. */
final class PreviewShowcaseDeviceTest {
    static String run(android.content.Context context) throws Exception {
        PaletteRoles roles = NativePaletteGenerator.generate(new PaletteSource(List.of(0xffbd4e55)), "TONAL_SPOT");
        ColorSettings base = ColorSettings.from(Map.of("seed", "#bd4e55"));
        PreviewShowcase showcase = new PreviewShowcase(context);
        showcase.update(roles, base, true);
        layout(showcase);
        List<PreviewPage> pages = pages(showcase);
        check(pages.size() == 4, "Four preview pages");
        String[] names = {"Стол", "Блокировка", "Шторка", "Приложение"};
        for (int i = 0; i < 4; i++) {
            check(pages.get(i).getContentDescription().toString().contains(
                    switch (i) { case 0 -> "рабочего стола"; case 1 -> "блокировки"; case 2 -> "шторки"; default -> "приложения"; }),
                    "Page " + names[i] + " has a fixed description");
            Bitmap dark = draw(pages.get(i));
            try {
                check(distinct(dark) >= 5, names[i] + " draws a real multi-color mockup");
                int probeX = i == 0 ? UiKit.dp(context, 40) : dark.getWidth() / 2;
                int probeY = i == 0 ? UiKit.dp(context, 50) : 8;
                check(dark.getPixel(probeX, probeY) == roles.color(PaletteRoles.Role.SURFACE, true),
                        names[i] + " uses the dark surface role");
                Bitmap again = draw(pages.get(i));
                try { check(again.sameAs(dark), names[i] + " is deterministic without timers"); }
                finally { again.recycle(); }
            } finally { dark.recycle(); }
        }

        showcase.setNight(false);
        Bitmap light = draw(pages.get(0));
        try {
            check(light.getPixel(UiKit.dp(context, 40), UiKit.dp(context, 50)) == roles.color(PaletteRoles.Role.SURFACE, false),
                    "Light theme uses the light surface role");
        } finally { light.recycle(); }

        // A private lock-clock override must change the lock page, not the others.
        ColorSettings override = ColorSettings.from(Map.of("seed", "#bd4e55", "lock_clock", "#ff0000"));
        showcase.update(roles, override, true);
        Bitmap clockDark = draw(pages.get(1));
        Bitmap homeDark = draw(pages.get(0));
        try {
            Bitmap clockPlain = draw(pages.get(1));
            try { check(clockDark.sameAs(clockPlain), "Same settings redraw identically"); }
            finally { clockPlain.recycle(); }
            Bitmap clockBase = drawWith(roles, base, pages.get(1));
            try { check(!clockDark.sameAs(clockBase), "Lock clock override changes the lock page"); }
            finally { clockBase.recycle(); }
            Bitmap homeBase = drawWith(roles, base, pages.get(0));
            try { check(homeDark.sameAs(homeBase), "Lock clock override leaves the home page unchanged"); }
            finally { homeBase.recycle(); }
        } finally { clockDark.recycle(); homeDark.recycle(); }

        // Notification dot on the home icon is a separate, configurable color.
        ColorSettings dotOverride = ColorSettings.from(Map.of("seed", "#bd4e55", "notification_dot", "#00ff00"));
        showcase.update(roles, dotOverride, true);
        Bitmap dotted = draw(pages.get(0));
        try {
            float density = context.getResources().getDisplayMetrics().density;
            check(dotted.getPixel(Math.round(306 * density), Math.round(40 * density)) == 0xff00ff00,
                    "Notification dot uses its own color");
            Bitmap plain = drawWith(roles, base, pages.get(0));
            try { check(!dotted.sameAs(plain), "Notification dot override changes the home mockup"); }
            finally { plain.recycle(); }
        } finally { dotted.recycle(); }

        // Invalid/unavailable roles must not crash or invent content.
        showcase.update(null, base, true);
        Bitmap empty = draw(pages.get(0));
        try { check(distinct(empty) <= 1, "Missing roles draw no invented palette"); }
        finally { empty.recycle(); }

        return "Four fixed pages (home/lock/shade/app), dark+light surface roles, deterministic redraw, "
                + "lock-clock override isolation, configurable notification-dot color and empty-roles safety passed; "
                + "no personal data reads";
    }

    private static Bitmap drawWith(PaletteRoles roles, ColorSettings settings, PreviewPage page) {
        page.update(roles, settings, true);
        return draw(page);
    }

    private static void layout(PreviewShowcase showcase) {
        int width = showcase.getContext().getResources().getDisplayMetrics().widthPixels;
        showcase.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        showcase.layout(0, 0, width, showcase.getMeasuredHeight());
    }

    private static List<PreviewPage> pages(View root) {
        var result = new ArrayList<PreviewPage>();
        collect(root, result);
        return result;
    }

    private static void collect(View view, List<PreviewPage> out) {
        if (view instanceof PreviewPage page) out.add(page);
        if (view instanceof ViewGroup group) for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i), out);
    }

    private static Bitmap draw(PreviewPage page) {
        int width = page.getWidth() > 0 ? page.getWidth() : page.getMeasuredWidth();
        int height = page.getHeight() > 0 ? page.getHeight() : page.getMeasuredHeight();
        if (width <= 0 || height <= 0) {
            width = page.getContext().getResources().getDisplayMetrics().widthPixels - 48;
            height = UiKit.dp(page.getContext(), 420);
            page.layout(0, 0, width, height);
        }
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        page.draw(new Canvas(bitmap));
        return bitmap;
    }

    private static int distinct(Bitmap bitmap) {
        Set<Integer> colors = new HashSet<>();
        for (int y = 0; y < bitmap.getHeight(); y += 6) {
            for (int x = 0; x < bitmap.getWidth(); x += 6) colors.add(bitmap.getPixel(x, y));
        }
        return colors.size();
    }

    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
