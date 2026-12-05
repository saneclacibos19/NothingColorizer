package dev.astra.nothingaccenticons;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import java.util.List;

/** Four equal cells per row; the leading add cell never participates in deletion. */
final class PaletteCollectionView extends LinearLayout {
    interface Actions {
        void add();
        void open(PaletteLibrary.Entry entry);
        void delete(PaletteLibrary.Entry entry);
        void deletionMode(boolean enabled);
    }
    private final Actions actions;
    private List<PaletteLibrary.Entry> entries = List.of();

    PaletteCollectionView(Context context, Actions actions) {
        super(context); this.actions = actions; setOrientation(VERTICAL);
        addView(UiKit.label(context, "Загрузка коллекции…", false));
    }

    void show(List<PaletteLibrary.Entry> entries, boolean deleting) {
        this.entries = List.copyOf(entries);
        removeAllViews();
        if (!entries.isEmpty() || deleting) {
            Button manage = UiKit.button(getContext(), deleting ? "Завершить удаление" : "Управление коллекцией", false);
            manage.setOnClickListener(view -> actions.deletionMode(!deleting)); addView(manage);
        }
        if (deleting) addView(UiKit.label(getContext(), "Нажмите крестик образца, чтобы подтвердить удаление. Цвета телефона не изменятся.", false));
        for (int start = 0; start < entries.size() + 1; start += 4) {
            LinearLayout row = new LinearLayout(getContext());
            for (int column = 0; column < 4; column++) {
                int index = start + column;
                if (index > entries.size()) {
                    row.addView(new android.view.View(getContext()), new LayoutParams(0, 1, 1)); continue;
                }
                PaletteLibrary.Entry entry = index == 0 ? null : entries.get(index - 1);
                Button cell = UiKit.paletteSample(getContext(), entry == null ? "Добавить" : entry.name(),
                        entry == null ? null : entry.document().source(), entry != null && deleting);
                cell.setContentDescription(entry == null ? "Добавить вариант в коллекцию" :
                        (deleting ? "Удалить вариант «" : "Открыть вариант «") + entry.name() + "», "
                                + (entry.document().source().isTriple() ? "три цвета" : "один цвет"));
                cell.setOnClickListener(view -> {
                    if (entry == null) actions.add();
                    else if (deleting) actions.delete(entry);
                    else actions.open(entry);
                });
                if (entry != null) cell.setOnLongClickListener(view -> { actions.deletionMode(true); return true; });
                row.addView(cell, new LayoutParams(0, -2, 1));
            }
            addView(row);
        }
        if (entries.isEmpty()) addView(UiKit.label(getContext(), "Здесь будут ваши цвета и сохранённые варианты. Начните с «+».", false));
    }

    void deletionMode(boolean enabled) { show(entries, enabled); }

    void showError(String error, Runnable retry) {
        removeAllViews();
        addView(UiKit.label(getContext(), "Не удалось прочитать коллекцию: " + error, false));
        Button button = UiKit.button(getContext(), "Повторить загрузку", false);
        button.setOnClickListener(view -> retry.run()); addView(button);
    }
}
