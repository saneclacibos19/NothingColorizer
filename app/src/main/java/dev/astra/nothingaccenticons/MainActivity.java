package dev.astra.nothingaccenticons;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Native editor for per-element overrides. */
public final class MainActivity extends Activity {
    private SettingsApp app;
    private SharedPreferences local;
    private Map<String, String> draft = new HashMap<>();
    private LinearLayout content;
    private ScrollView scroll;
    private TextView status;
    private String lastShownResult;
    private String pendingExport;
    /** Shared colour for every element that follows the global mode. */
    private static final String GLOBAL = "global";
    private static final int EXPORT_SETTINGS = 1, IMPORT_SETTINGS = 2,
            EXPORT_COLLECTION = 3, IMPORT_COLLECTION = 4;
    private final Runnable connectionChanged = this::updateStatus;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        app = (SettingsApp) getApplication();
        local = getSharedPreferences("draft", MODE_PRIVATE);
        local.getAll().forEach((key, value) -> { if (value instanceof String text) draft.put(key, text); });
        if (state != null) {
            pendingExport = state.getString("export");
            try { draft = SettingsDocument.decode(state.getString("draft", "")); }
            catch (Exception ignored) { /* The last locally saved values are still available. */ }
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(android.graphics.Color.BLACK);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView title = UiKit.label(this, "Элементы", true);
        title.setTextSize(30); title.setPadding(dp(20), dp(18), 0, dp(2));
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button gear = UiKit.button(this, "⚙", false);
        gear.setContentDescription("Настройки");
        gear.setTextSize(24);
        gear.setPadding(0, 0, 0, 0);
        gear.setOnClickListener(view -> guarded(this::showSettings));
        LinearLayout.LayoutParams gearLayout = new LinearLayout.LayoutParams(dp(56), dp(48));
        gearLayout.rightMargin = dp(20);
        header.addView(gear, gearLayout);
        root.addView(header);
        status = UiKit.label(this, "", false);
        status.setTextSize(12); status.setMaxLines(3);
        status.setPadding(dp(20), dp(4), dp(20), dp(12));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        root.addView(status);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true); scroll.setClipToPadding(false);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        content.setPadding(padding, padding, padding, padding);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            var bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        setContentView(root);
        app.listener = connectionChanged;
        render();
    }

    private void showSettings() {
        String[] items = {"Сохранить пресет элементов", "Загрузить пресет элементов",
                "Экспортировать настройки", "Импортировать настройки", "Экспортировать коллекцию",
                "Импортировать коллекцию", "Сбросить настройки элементов"};
        new AlertDialog.Builder(this).setTitle("Настройки").setItems(items, (dialog, index) -> guarded(() -> {
            switch (index) {
                case 0 -> savePreset();
                case 1 -> loadPreset();
                case 2 -> {
                    pendingExport = SettingsDocument.encode(validatedDraft());
                    pickDocument(EXPORT_SETTINGS, "nothing-accent.json");
                }
                case 3 -> pickDocument(IMPORT_SETTINGS, null);
                case 4 -> pickDocument(EXPORT_COLLECTION, "nothing-accent-collection.json");
                case 5 -> pickDocument(IMPORT_COLLECTION, null);
                case 6 -> confirm("Вернуть всем элементам акцент Iconify и сбросить точечную шкалу?", () -> {
                    draft.clear();
                    render();
                    message("Черновик сброшен. Нажмите «Сохранить и применить».");
                });
            }
        })).setNegativeButton("Закрыть", null).show();
    }

    private PaletteLibrary library() throws Exception {
        PaletteLibrary library = new PaletteLibrary(new File(getFilesDir(), "palette-library.json"));
        Map<String, String> legacy = new HashMap<>();
        getSharedPreferences("presets", MODE_PRIVATE).getAll().forEach((name, value) -> {
            if (!(value instanceof String text)) throw new IllegalArgumentException("Повреждён старый пресет");
            legacy.put(name, text);
        });
        library.migrateLegacy(legacy);
        return library;
    }

    private void savePreset() throws Exception {
        PaletteDocument document = PaletteDocument.decode(SettingsDocument.encode(validatedDraft()));
        android.widget.EditText name = new android.widget.EditText(this);
        name.setSingleLine(true);
        name.setHint("Название пресета");
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});
        new AlertDialog.Builder(this).setTitle("Сохранить пресет элементов").setView(name)
                .setNegativeButton("Отмена", null).setPositiveButton("Сохранить", (d, w) -> guarded(() -> {
                    String title = name.getText().toString().trim();
                    if (title.isEmpty()) throw new IllegalArgumentException("Введите название пресета");
                    app.execute(() -> {
                        PaletteLibrary library = library();
                        var previous = library.entries().stream().filter(entry -> title.equals(entry.name())).findFirst();
                        if (previous.isPresent()) {
                            var entry = previous.get();
                            library.edit(entry.id(), title, new PaletteDocument(document.settings(), entry.document().source()));
                        }
                        else library.add(title, document);
                        return "Пресет сохранён: " + title;
                    });
                })).show();
    }

    private void loadPreset() {
        app.execute(() -> {
            var entries = library().entries();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || entries.isEmpty()) return;
                new AlertDialog.Builder(this).setTitle("Загрузить пресет элементов")
                        .setItems(entries.stream().map(PaletteLibrary.Entry::name).toArray(String[]::new),
                                (d, index) -> loadDraft(entries.get(index).document().settings()))
                        .setNegativeButton("Отмена", null).show();
            });
            return entries.isEmpty() ? "Сохранённых пресетов нет." : "Выберите пресет для черновика.";
        });
    }

    private void loadDraft(Map<String, String> values) {
        draft = new HashMap<>(values);
        render();
        message("Черновик обновлён. Нажмите «Сохранить и применить».");
    }

    private void confirm(String text, Runnable action) {
        new AlertDialog.Builder(this).setMessage(text).setNegativeButton("Отмена", null)
                .setPositiveButton("Продолжить", (d, w) -> guarded(action::run)).show();
    }

    private void pickDocument(int request, String name) {
        Intent picker = new Intent(name == null ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
        if (name != null) picker.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(picker, request);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        String snapshot = pendingExport;
        if (request == EXPORT_SETTINGS) pendingExport = null;
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (request == EXPORT_COLLECTION || request == EXPORT_SETTINGS && snapshot != null) {
            app.execute(() -> {
                String text = request == EXPORT_COLLECTION ? library().exportCollection() : snapshot;
                try (var output = getContentResolver().openOutputStream(uri, "wt")) {
                    if (output == null) throw new IllegalStateException("Файл недоступен");
                    output.write(text.getBytes(StandardCharsets.UTF_8));
                }
                return "Резервная копия экспортирована.";
            });
        } else if (request == IMPORT_SETTINGS || request == IMPORT_COLLECTION) {
            app.execute(() -> {
                int limit = request == IMPORT_SETTINGS ? 32768 : 1024 * 1024;
                String text;
                try (var input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new IllegalStateException("Файл недоступен");
                    byte[] bytes = input.readNBytes(limit + 1);
                    if (bytes.length > limit) throw new IllegalArgumentException("Файл слишком большой");
                    text = new String(bytes, StandardCharsets.UTF_8);
                }
                if (request == IMPORT_SETTINGS) {
                    var values = SettingsDocument.decode(text);
                    runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) loadDraft(values); });
                    return "Настройки импортированы в черновик, цвета не изменены.";
                }
                var entries = PaletteLibrary.decodeCollection(text);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) confirm("Добавить варианты в коллекцию, сохранив существующие?", () ->
                            app.execute(() -> {
                                library().merge(entries);
                                return "Коллекция импортирована, цвета не изменены.";
                            }));
                });
                return "Подтвердите импорт коллекции.";
            });
        }
    }

    private void render() {
        int position = scroll.getScrollY();
        content.removeAllViews();
        updateStatus();
        elements();
        scroll.post(() -> scroll.scrollTo(0, position));
    }

    private void elements() {
        button("Сохранить и применить", this::publishElements);
        label("Акцент задаётся в Iconify. Здесь можно изменить цвет отдельных элементов или оставить их штатными.", false);
        Switch master = new Switch(this);
        master.setText("Окрашивать элементы");
        master.setChecked(!"false".equals(draft.get("enabled")));
        master.setOnCheckedChangeListener((view, checked) -> draft.put("enabled", Boolean.toString(checked)));
        content.addView(master);
        label("Общая окраска", true);
        colorRow(GLOBAL, "Все элементы сразу", draft.getOrDefault(GLOBAL, "accent"));
        label("Один цвет и насыщенность для всех элементов, у которых не выбран свой.", false);
        section("Экран блокировки", ColorSettings.Group.LOCK_CLOCK, ColorSettings.Group.LOCK_DATE,
                ColorSettings.Group.LOCK_RING, ColorSettings.Group.LOCK_FINGERPRINT, ColorSettings.Group.LOCK_UNLOCK,
                ColorSettings.Group.LOCK_PADLOCK,
                ColorSettings.Group.LOCK_SCANNING,
                ColorSettings.Group.LOCK_ALARM, ColorSettings.Group.LOCK_CHARGING);
        section("Рабочий стол", ColorSettings.Group.ICONS, ColorSettings.Group.FOLDERS, ColorSettings.Group.EMOJI,
                ColorSettings.Group.NOTIFICATION_DOT, ColorSettings.Group.NAVIGATION);
        section("Шторка уведомлений", ColorSettings.Group.QS, ColorSettings.Group.HEADER, ColorSettings.Group.STATUS,
                ColorSettings.Group.BATTERY, ColorSettings.Group.BRIGHTNESS, ColorSettings.Group.VOLUME);
        widgets();
    }

    private void section(String title, ColorSettings.Group... groups) {
        label(title, true);
        for (ColorSettings.Group group : groups) colorRow(group.key, group.title, draft.getOrDefault(group.key, "accent"));
    }

    private void colorRow(String key, String title, String mode) {
        Button row = button(title + "\n" + modeName(mode), () -> chooseColor(key, title, mode));
        if (!mode.equals("stock")) UiKit.swatch(row, displayColor(mode));
    }

    private void widgets() {
        label("Виджеты", true);
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) {
            colorRow(kind.key, kind.title, WidgetKinds.mode(draft, kind));
        }
    }

    private void pointsDialog() {
        LinearLayout panel = new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), 0, dp(20), 0);
        TextView note = new TextView(this);
        note.setText("Только шкала виджета «Экранное время». Активные точки показывают использование, неактивные — остаток шкалы. Без виджета или в штатном режиме настройка не действует.");
        panel.addView(note);
        android.widget.SeekBar brightness = pointsSlider(panel, "Яркость активных точек", 50, 150, PointsColors.brightness(draft));
        android.widget.SeekBar visibility = pointsSlider(panel, "Выделение неактивных точек", 0, 60, PointsColors.visibility(draft));
        new AlertDialog.Builder(this).setTitle("Точки виджета «Экранное время»").setView(panel)
                .setPositiveButton("В черновик", (dialog, which) -> {
                    draft.put(PointsColors.BRIGHTNESS, Integer.toString(50 + brightness.getProgress()));
                    draft.put(PointsColors.VISIBILITY, Integer.toString(visibility.getProgress()));
                    message("Нажмите «Сохранить и применить», чтобы обновить виджеты.");
                }).setNeutralButton("Сбросить", (dialog, which) -> {
                    draft.remove(PointsColors.BRIGHTNESS); draft.remove(PointsColors.VISIBILITY);
                    message("Шкала сброшена в черновике. Нажмите «Сохранить и применить».");
                }).setNegativeButton("Отмена", null).show();
    }

    private android.widget.SeekBar pointsSlider(LinearLayout panel, String title, int min, int max, int value) {
        TextView label = new TextView(this); panel.addView(label);
        android.widget.SeekBar slider = new android.widget.SeekBar(this);
        slider.setMax(max - min); slider.setProgress(value - min);
        slider.setId(View.generateViewId()); label.setLabelFor(slider.getId());
        label.setText(title + ": " + value + "%");
        slider.setContentDescription(title);
        slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                label.setText(title + ": " + (min + progress) + "%");
            }
            public void onStartTrackingTouch(android.widget.SeekBar bar) { }
            public void onStopTrackingTouch(android.widget.SeekBar bar) { }
        });
        panel.addView(slider, new LinearLayout.LayoutParams(-1, dp(48)));
        return slider;
    }

    private void chooseColor(String key, String title, String current) {
        boolean all = GLOBAL.equals(key);
        String[] choices = all
                ? new String[]{"Акцент Iconify / системы", "Свой цвет"}
                : new String[]{"Акцент Iconify / системы", "Свой цвет", "Не перекрашивать"};
        if (WidgetKinds.Kind.SCREEN_TIME.key.equals(key)) {
            choices = new String[]{choices[0], choices[1], choices[2], "Яркость точек"};
        }
        new AlertDialog.Builder(this).setTitle(title)
                .setSingleChoiceItems(choices,
                        switch (current) { case "stock" -> all ? 0 : 2; case "global", "accent" -> 0; default -> 1; },
                        (dialog, index) -> {
                            dialog.dismiss();
                            if (index == 3) pointsDialog();
                            else if (index == 1) ColorEditor.show(this, key, displayColor(current));
                            else { draft.put(key, index == 0 ? "accent" : "stock"); render(); }
                        }).setNegativeButton("Отмена", null).show();
    }

    void setDraftColor(String key, int color) {
        draft.put(key, String.format(java.util.Locale.ROOT, "#%06x", color & 0xffffff));
        render();
    }

    private Map<String, String> validatedDraft() {
        SettingsDocument.validate(draft);
        return new HashMap<>(draft);
    }

    private void saveLocal(Map<String, String> values) {
        SharedPreferences.Editor edit = local.edit().clear();
        values.forEach(edit::putString);
        if (!edit.commit()) throw new IllegalStateException("Локальные настройки не сохранены");
    }

    private void publishElements() {
        Map<String, String> values = validatedDraft();
        app.execute(() -> {
            saveLocal(values);
            int targets = publishRemote(values);
            return targets == 0 ? "Настройки сохранены. Новых изменений для применения нет."
                    : "Настройки сохранены. " + (targets == ApplyTargets.LAUNCHER ? "Лаунчер" : targets == ApplyTargets.SYSTEM_UI
                    ? "Системный интерфейс" : "Лаунчер и системный интерфейс") + " обновятся автоматически.";
        });
    }

    private int publishRemote(Map<String, String> values) {
        SharedPreferences remote = app.remote();
        int targets = ApplyTargets.changed(remote.getAll(), values);
        SharedPreferences.Editor editor = remote.edit().clear();
        values.forEach(editor::putString);
        if (!editor.commit()) throw new IllegalStateException("Vector не подтвердил сохранение");
        if (targets != 0) {
            String token = java.util.UUID.randomUUID().toString();
            int user = ApplyTargets.userIdForUid(android.os.Process.myUid());
            SharedPreferences.Editor commands = app.commands().edit();
            if ((targets & ApplyTargets.LAUNCHER) != 0) commands.putString(ApplyTargets.commandKey(ApplyTargets.LAUNCHER, user), token);
            if ((targets & ApplyTargets.SYSTEM_UI) != 0) commands.putString(ApplyTargets.commandKey(ApplyTargets.SYSTEM_UI, user), token);
            if (!commands.commit()) throw new IllegalStateException("Настройки сохранены, но запрос применения не подтверждён");
        }
        return targets;
    }


    private void updateStatus() {
        if (status != null) status.setText((app.connected() ? "Модуль подключён. " : "Модуль недоступен. ")
                + (app.busy.get() ? "Выполняется операция…" : app.result));
        if (!app.busy.get() && !app.result.equals(lastShownResult) && app.result.startsWith("Ошибка:")) {
            lastShownResult = app.result;
            if (!isFinishing() && !isDestroyed()) new AlertDialog.Builder(this).setMessage(app.result)
                    .setPositiveButton("Понятно", null).show();
        }
    }

    private void message(String text) { app.result = text; updateStatus(); }
    private TextView label(String text, boolean heading) {
        TextView view = UiKit.label(this, text, heading); content.addView(view); return view;
    }
    private Button button(String text, Action action) {
        Button button = UiKit.button(this, text, text.startsWith("Применить") || text.equals("Сохранить и применить"));
        button.setOnClickListener(view -> guarded(action)); content.addView(button); return button;
    }
    private void guarded(Action action) {
        if (app.busy.get()) { message("Дождитесь завершения текущей операции"); return; }
        try { action.run(); }
        catch (Exception error) { message("Ошибка: " + error.getMessage()); }
    }
    private static String modeName(String mode) {
        return switch (mode) {
            case "global", "accent" -> "Акцент Iconify / системы";
            case "stock" -> "Не перекрашивать";
            default -> "Свой цвет · " + mode;
        };
    }
    private int displayColor(String mode) {
        if (mode.equals("global") || mode.equals("accent") || mode.equals("stock")) return UiKit.accent(this);
        try { return ColorSettings.parseColor(mode); }
        catch (IllegalArgumentException error) { return 0xff666666; }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private interface Action { void run() throws Exception; }

    @Override protected void onSaveInstanceState(Bundle state) {
        try { state.putString("draft", SettingsDocument.encode(draft)); }
        catch (Exception ignored) { /* Invalid unsaved input must not replace saved settings. */ }
        state.putString("export", pendingExport);
        super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy() {
        if (app.listener == connectionChanged) app.listener = null;
        super.onDestroy();
    }
}
