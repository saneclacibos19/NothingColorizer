package dev.astra.nothingaccenticons;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.widget.Button;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class PaletteCollectionDeviceTest {
    static void run(Context context) {
        var source = new PaletteSource(List.of(0xffff0000, 0xff00ff00, 0xff0000ff));
        Bitmap bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        try {
            PaletteSwatch swatch = new PaletteSwatch(source, false); swatch.setBounds(0, 0, 64, 64);
            swatch.draw(new Canvas(bitmap));
            check(bitmap.getPixel(44, 20) == 0xffff0000 && bitmap.getPixel(32, 48) == 0xff00ff00
                    && bitmap.getPixel(20, 20) == 0xff0000ff, "Three actual source-color sectors");
            bitmap.eraseColor(0); swatch.setAlpha(128); swatch.draw(new Canvas(bitmap));
            check(bitmap.getPixel(44, 20) >>> 24 == 128, "Drawable alpha honored");
            swatch.setAlpha(255); swatch.setState(new int[]{android.R.attr.state_selected});
            bitmap.eraseColor(0); swatch.draw(new Canvas(bitmap));
            check(bitmap.getPixel(32, 1) >>> 24 > 0, "Selected basic color has visible outer ring");
            bitmap.eraseColor(0); PaletteSwatch add = new PaletteSwatch(null, true); add.setBounds(0, 0, 64, 64); add.draw(new Canvas(bitmap));
            check(bitmap.getPixel(53, 11) != 0xffb3261e, "Add swatch never gets delete badge");
        } finally { bitmap.recycle(); }
        var entries = new ArrayList<PaletteLibrary.Entry>();
        for (int i = 0; i < 8; i++) entries.add(new PaletteLibrary.Entry("sample-" + i, "Вариант " + i,
                new PaletteDocument(Map.of(), source)));
        int[] calls = new int[4];
        PaletteCollectionView grid = new PaletteCollectionView(context, new PaletteCollectionView.Actions() {
            public void add() { calls[0]++; }
            public void open(PaletteLibrary.Entry entry) { calls[1]++; }
            public void delete(PaletteLibrary.Entry entry) { calls[2]++; }
            public void deletionMode(boolean enabled) { calls[3] = enabled ? 1 : -1; }
        });
        grid.show(entries, false);
        var rows = rows(grid);
        check(rows.size() == 3 && rows.stream().allMatch(row -> row.getChildCount() == 4), "Plus occupies first of four cells; rows grow downwards");
        Button add = (Button) rows.get(0).getChildAt(0), first = (Button) rows.get(0).getChildAt(1);
        add.performClick(); first.performClick(); first.performLongClick();
        check(calls[0] == 1 && calls[1] == 1 && calls[2] == 0 && calls[3] == 1, "Add/open/hold enter deletion, never auto-delete");
        grid.show(entries, true); rows = rows(grid);
        check(((Button) rows.get(0).getChildAt(0)).getContentDescription().toString().startsWith("Добавить"), "Plus remains accessible add action");
        ((Button) rows.get(0).getChildAt(1)).performClick(); check(calls[2] == 1, "Delete intent routed separately for confirmation");
        ((Button) grid.getChildAt(0)).performClick(); check(calls[3] == -1, "Visible exit from deletion mode");
        grid.show(List.of(), true);
        check(grid.getChildAt(0) instanceof Button, "Exit remains reachable after removing last sample");
        for (int count : new int[]{0, 1, 3, 4, 5, 17}) {
            var samples = new ArrayList<PaletteLibrary.Entry>();
            for (int i = 0; i < count; i++) samples.add(new PaletteLibrary.Entry("id-" + i, "Образец " + i,
                    new PaletteDocument(Map.of(), source)));
            grid.show(samples, false);
            check(rows(grid).size() == (count + 4) / 4 && rows(grid).stream().allMatch(row -> row.getChildCount() == 4),
                    "Four-column boundary count " + count);
        }
        String[] selected = {null};
        BasicColorRow basics = new BasicColorRow(context, preset -> selected[0] = preset.name());
        LinearLayout choices = (LinearLayout) basics.getChildAt(0);
        check(choices.getChildCount() == ColorPreset.BUILT_IN.size(), "Built-in row contains only real colors, no ellipsis cell");
        basics.selectedSeed("#9A6849");
        check(choices.getChildAt(6).isSelected() && !choices.getChildAt(0).isSelected(), "HEX selects matching source regardless of case");
        ((Button) choices.getChildAt(7)).performClick();
        check("Роза".equals(selected[0]) && choices.getChildAt(7).isSelected(), "Scrollable built-in color selection");
        for (int i = 0; i < choices.getChildCount(); i++) {
            check(choices.getChildAt(i).getLayoutParams().width >= UiKit.dp(context, 48), "Built-in touch target never shrinks with color count");
        }
    }
    private static List<LinearLayout> rows(LinearLayout grid) {
        var result = new ArrayList<LinearLayout>();
        for (int i = 0; i < grid.getChildCount(); i++) if (grid.getChildAt(i) instanceof LinearLayout row) result.add(row);
        return result;
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
