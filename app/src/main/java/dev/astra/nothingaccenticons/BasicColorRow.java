package dev.astra.nothingaccenticons;

import android.content.Context;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import java.util.List;
import java.util.function.Consumer;

/** Fixed-width source swatches stay touchable as the number of built-ins grows. */
final class BasicColorRow extends HorizontalScrollView {
    private final LinearLayout row;

    BasicColorRow(Context context, Consumer<ColorPreset> choose) {
        super(context);
        setHorizontalScrollBarEnabled(false);
        setContentDescription("Основные цвета, горизонтальная прокрутка");
        row = new LinearLayout(context);
        for (ColorPreset preset : ColorPreset.BUILT_IN) {
            Button button = UiKit.paletteSample(context, preset.name(),
                    new PaletteSource(List.of(ColorSettings.parseColor(preset.seed()))), false);
            button.setContentDescription("Выбрать основной цвет «" + preset.name() + "», " + preset.seed());
            button.setOnClickListener(view -> { selectedSeed(preset.seed()); choose.accept(preset); });
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(UiKit.dp(context, 80), -2);
            layout.rightMargin = UiKit.dp(context, 8); row.addView(button, layout);
        }
        addView(row);
    }

    void selectedSeed(String hex) {
        for (int i = 0; i < ColorPreset.BUILT_IN.size(); i++) {
            row.getChildAt(i).setSelected(ColorPreset.BUILT_IN.get(i).seed().equalsIgnoreCase(hex.trim()));
        }
    }
}
