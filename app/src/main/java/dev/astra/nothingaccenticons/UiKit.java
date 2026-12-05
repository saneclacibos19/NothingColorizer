package dev.astra.nothingaccenticons;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.Button;
import android.widget.TextView;
import android.widget.LinearLayout;

/** Small native visual vocabulary; no UI framework or idle animation. */
final class UiKit {
    static final int TEXT = 0xfff5f5f5, MUTED = 0xffa8a8a8, SURFACE = 0xff151515;
    static int dp(Context context, int value) { return Math.round(context.getResources().getDisplayMetrics().density * value); }
    static int accent(Context context) { return AccentColors.resolve(context, android.R.color.system_accent1_200); }

    static TextView label(Context context, String text, boolean heading) {
        TextView view = new TextView(context);
        view.setText(text); view.setTextColor(heading ? TEXT : MUTED);
        view.setTextSize(heading ? 25 : 14);
        view.setTypeface(Typeface.create(heading ? "sans-serif-condensed" : "sans-serif", Typeface.NORMAL));
        view.setPadding(0, dp(context, heading ? 24 : 8), 0, dp(context, heading ? 12 : 8));
        view.setLineSpacing(dp(context, 3), 1);
        view.setAccessibilityHeading(heading);
        return view;
    }

    static Button button(Context context, String text, boolean primary) {
        Button button = new Button(context);
        button.setText(text); button.setAllCaps(false); button.setTextSize(15);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        int fill = primary ? accent(context) : SURFACE;
        button.setTextColor(primary && Color.luminance(fill) > 0.4f ? Color.BLACK : TEXT);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff), shape(context, fill, 14), null));
        button.setPadding(dp(context, 18), dp(context, 12), dp(context, 18), dp(context, 12));
        button.setMinHeight(dp(context, 52));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(context, 5); params.bottomMargin = dp(context, 5);
        button.setLayoutParams(params);
        return button;
    }

    static void tab(Button button, boolean selected) {
        int fill = selected ? accent(button.getContext()) : SURFACE;
        button.setSelected(selected);
        button.setTextColor(selected && Color.luminance(fill) > 0.4f ? Color.BLACK : TEXT);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                shape(button.getContext(), fill, 14), null));
    }

    static GradientDrawable shape(Context context, int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color); drawable.setCornerRadius(dp(context, radius)); return drawable;
    }

    static void swatch(Button button, int color) {
        GradientDrawable dot = new GradientDrawable(); dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color); dot.setStroke(dp(button.getContext(), 1), 0x55888888);
        int size = dp(button.getContext(), 24); dot.setBounds(0, 0, size, size);
        button.setCompoundDrawablesRelative(dot, null, null, null);
        button.setCompoundDrawablePadding(dp(button.getContext(), 14));
        button.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
    }

    static Button paletteSample(Context context, String name, PaletteSource source, boolean deleting) {
        Button button = button(context, name, false);
        button.setMinWidth(0); button.setMinHeight(dp(context, 104)); button.setTextSize(12);
        button.setMaxLines(3); button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        button.setPadding(dp(context, 2), dp(context, 6), dp(context, 2), dp(context, 6));
        button.setGravity(android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff), shape(context, Color.TRANSPARENT, 16), null));
        PaletteSwatch swatch = new PaletteSwatch(source, deleting);
        swatch.setBounds(0, 0, dp(context, 64), dp(context, 64));
        button.setCompoundDrawablesRelative(null, swatch, null, null);
        button.setCompoundDrawablePadding(dp(context, 4));
        return button;
    }
}
