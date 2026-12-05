package dev.astra.nothingaccenticons;

import android.content.Context;
import android.graphics.Color;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

/** Four fixed preview pages with a page indicator and an explicit light/dark switch. */
final class PreviewShowcase extends LinearLayout {
    private static final String[] TITLES = {"Стол", "Блокировка", "Шторка", "Приложение"};
    private final PreviewPage[] pages = new PreviewPage[4];
    private final Button[] tabs = new Button[4];
    private final Button light, dark;
    private final HorizontalScrollView scroll;
    private final int pageWidth;
    private PaletteRoles roles;
    private ColorSettings settings;
    private boolean night;
    private java.util.function.Consumer<Boolean> nightListener;

    void setNightListener(java.util.function.Consumer<Boolean> listener) { this.nightListener = listener; }

    PreviewShowcase(Context context) {
        super(context);
        setOrientation(VERTICAL);
        pageWidth = Math.max(UiKit.dp(context, 260),
                context.getResources().getDisplayMetrics().widthPixels - UiKit.dp(context, 48));
        LinearLayout pageRow = new LinearLayout(context);
        for (int i = 0; i < 4; i++) {
            final int index = i;
            Button tab = UiKit.button(context, TITLES[i], false);
            tab.setTextSize(12); tab.setMinWidth(0); tab.setMinHeight(UiKit.dp(context, 44));
            tab.setPadding(UiKit.dp(context, 4), UiKit.dp(context, 8), UiKit.dp(context, 4), UiKit.dp(context, 8));
            tab.setContentDescription("Страница предпросмотра «" + TITLES[i] + "»");
            tab.setOnClickListener(view -> showPage(index));
            tabs[i] = tab;
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -2, 1);
            layout.leftMargin = UiKit.dp(context, i == 0 ? 0 : 4);
            pageRow.addView(tab, layout);
        }
        addView(pageRow);
        LinearLayout themeRow = new LinearLayout(context);
        light = UiKit.button(context, "Светлая тема", false);
        dark = UiKit.button(context, "Тёмная тема", false);
        light.setContentDescription("Показать светлую тему");
        dark.setContentDescription("Показать тёмную тему");
        light.setOnClickListener(view -> setNight(false));
        dark.setOnClickListener(view -> setNight(true));
        themeRow.addView(light, new LinearLayout.LayoutParams(0, -2, 1));
        themeRow.addView(dark, new LinearLayout.LayoutParams(0, -2, 1));
        addView(themeRow);
        scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = new LinearLayout(context);
        PreviewPage.Kind[] kinds = {PreviewPage.Kind.HOME, PreviewPage.Kind.LOCK,
                PreviewPage.Kind.SHADE, PreviewPage.Kind.APP};
        for (int i = 0; i < 4; i++) {
            PreviewPage page = new PreviewPage(context, kinds[i]);
            pages[i] = page;
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(pageWidth, UiKit.dp(context, 460));
            layout.leftMargin = UiKit.dp(context, i == 0 ? 0 : 8);
            layout.rightMargin = UiKit.dp(context, i == 3 ? 0 : 8);
            strip.addView(page, layout);
        }
        scroll.addView(strip);
        addView(scroll);
        scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> updateTabs(x));
        updateTabs(0);
        setNight(true);
    }

    void update(PaletteRoles roles, ColorSettings settings, boolean night) {
        this.roles = roles; this.settings = settings; this.night = night;
        for (PreviewPage page : pages) page.update(roles, settings, night);
        tabState();
    }

    void setNight(boolean value) {
        night = value;
        for (PreviewPage page : pages) page.update(roles, settings, night);
        tabState();
        if (nightListener != null) nightListener.accept(value);
    }

    private void showPage(int index) {
        scroll.smoothScrollTo(index * (pageWidth + UiKit.dp(getContext(), 16)), 0);
        updateTabs(index * (pageWidth + UiKit.dp(getContext(), 16)));
    }

    private void updateTabs(int x) {
        int step = pageWidth + UiKit.dp(getContext(), 16);
        int current = Math.max(0, Math.min(3, Math.round(x / (float) step)));
        for (int i = 0; i < 4; i++) UiKit.tab(tabs[i], i == current);
    }

    private void tabState() {
        UiKit.tab(light, !night);
        UiKit.tab(dark, night);
    }
}
