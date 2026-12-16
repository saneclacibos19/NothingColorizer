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
import android.widget.FrameLayout;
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
    private TextView heading;
    private Button corner;
    private String lastShownResult;
    /** The collection editor shows the same rows, saves to the library instead of applying. */
    private boolean creating;
    /** Long-press on a collection shows a delete badge on every card; toggled in place, no rebuild. */
    private boolean deleting;
    private final java.util.List<View> badges = new java.util.ArrayList<>();
    private Map<String, String> beforeCreating = new HashMap<>();
    /** Shared colour for every element that follows the global mode. */
    private static final String GLOBAL = "global";
    private static final int EXPORT_BACKUP = 1, IMPORT_BACKUP = 2;
    private final Runnable connectionChanged = this::updateStatus;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        app = (SettingsApp) getApplication();
        local = getSharedPreferences("draft", MODE_PRIVATE);
        local.getAll().forEach((key, value) -> { if (value instanceof String text) draft.put(key, text); });
        if (state != null) {
            try { draft = SettingsDocument.decode(state.getString("draft", "")); }
            catch (Exception ignored) { /* The last locally saved values are still available. */ }
            creating = state.getBoolean("creating", false);
            if (creating) {
                try { beforeCreating = SettingsDocument.decode(state.getString("before", "")); }
                catch (Exception ignored) { creating = false; }
            }
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(android.graphics.Color.BLACK);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        heading = UiKit.label(this, getString(R.string.title_elements), true);
        heading.setTextSize(30); heading.setPadding(dp(20), dp(18), 0, dp(2));
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        corner = UiKit.button(this, "⚙", false);
        corner.setTextSize(24);
        corner.setPadding(0, 0, 0, 0);
        corner.setOnClickListener(view -> { if (creating) cancelCollection(); else guarded(this::showSettings); });
        LinearLayout.LayoutParams cornerLayout = new LinearLayout.LayoutParams(dp(56), dp(48));
        cornerLayout.rightMargin = dp(20);
        header.addView(corner, cornerLayout);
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
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                () -> { if (creating) cancelCollection(); else finish(); });
        app.listener = connectionChanged;
        render();
        UpdateChecker.autoCheck(this);
    }

    /** Three actions on cards: collections are created and loaded on the Elements screen. */
    private void showSettings() {
        setDeleteMode(false);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(4), dp(20), dp(4));
        TextView hint = UiKit.label(this, getString(R.string.settings_hint), false);
        hint.setTextSize(13);
        panel.addView(hint);
        panel.addView(card(getString(R.string.settings_reset), getString(R.string.settings_reset_hint),
                () -> confirm(getString(R.string.settings_reset_confirm), () -> {
                    draft.clear();
                    render();
                    message(getString(R.string.draft_reset));
                })));
        panel.addView(card(getString(R.string.settings_export), getString(R.string.settings_export_hint),
                () -> pickDocument(EXPORT_BACKUP, "nothing-colorizer-backup.json")));
        panel.addView(card(getString(R.string.settings_import), getString(R.string.settings_import_hint),
                () -> pickDocument(IMPORT_BACKUP, null)));
        panel.addView(card(getString(R.string.settings_update), getString(R.string.settings_update_hint),
                () -> UpdateChecker.check(this, true)));
        new AlertDialog.Builder(this).setTitle(R.string.settings_title).setView(panel)
                .setNegativeButton(R.string.close, null).show();
    }

    /** Title, one line of context, ripple surface, tappable as a whole. */
    private View card(String title, String description, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(14), dp(18), dp(14));
        card.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33ffffff), UiKit.shape(this, UiKit.SURFACE, 16), null));
        TextView head = UiKit.label(this, title, false);
        head.setTextColor(UiKit.TEXT);
        head.setTextSize(16);
        head.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        head.setPadding(0, 0, 0, dp(2));
        TextView detail = UiKit.label(this, description, false);
        detail.setTextSize(12);
        detail.setPadding(0, 0, 0, 0);
        card.addView(head);
        card.addView(detail);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2);
        layout.bottomMargin = dp(10);
        card.setLayoutParams(layout);
        return card;
    }

    private PaletteLibrary library() throws Exception {
        PaletteLibrary library = new PaletteLibrary(new File(getFilesDir(), "palette-library.json"));
        Map<String, String> legacy = new HashMap<>();
        getSharedPreferences("presets", MODE_PRIVATE).getAll().forEach((name, value) -> {
            if (!(value instanceof String text)) throw new IllegalArgumentException(getString(R.string.error_preset_damaged));
            legacy.put(name, text);
        });
        library.migrateLegacy(legacy);
        return library;
    }

    private void loadDraft(Map<String, String> values) {
        setDeleteMode(false);
        draft = new HashMap<>(values);
        render();
        message(getString(R.string.draft_updated));
    }

    private void confirm(String text, Runnable action) {
        new AlertDialog.Builder(this).setMessage(text).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.proceed, (d, w) -> guarded(action::run)).show();
    }

    private void pickDocument(int request, String name) {
        Intent picker = new Intent(name == null ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
        if (name != null) picker.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(picker, request);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (request == EXPORT_BACKUP) {
            Map<String, String> settings;
            try { settings = validatedDraft(); }
            catch (Exception error) {
                message(getString(R.string.error_prefix, String.valueOf(error.getMessage())));
                return;
            }
            app.execute(() -> {
                String text = library().exportBackup(settings);
                try (var output = getContentResolver().openOutputStream(uri, "wt")) {
                    if (output == null) throw new IllegalStateException(getString(R.string.file_unavailable));
                    output.write(text.getBytes(StandardCharsets.UTF_8));
                }
                return getString(R.string.export_done);
            });
        } else if (request == IMPORT_BACKUP) {
            app.execute(() -> {
                String text;
                try (var input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new IllegalStateException(getString(R.string.file_unavailable));
                    byte[] bytes = input.readNBytes(1024 * 1024 + 1);
                    if (bytes.length > 1024 * 1024) throw new IllegalArgumentException(getString(R.string.file_too_large));
                    text = new String(bytes, StandardCharsets.UTF_8);
                }
                var backup = PaletteLibrary.decodeBackup(text);
                boolean withSettings = !backup.settings().isEmpty();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    confirm(getString(withSettings ? R.string.import_backup_confirm : R.string.import_collection_confirm),
                            () -> app.execute(() -> {
                                library().merge(backup.entries());
                                if (withSettings) runOnUiThread(() -> {
                                    draft = new HashMap<>(backup.settings());
                                    render();
                                });
                                return withSettings
                                        ? getString(R.string.backup_imported, backup.entries().size())
                                        : getString(R.string.collection_imported);
                            }));
                });
                return getString(R.string.collection_confirm_pending);
            });
        }
    }

    @Override protected void onResume() {
        super.onResume();
        // Delete mode is a transient hint; leaving the screen drops it.
        setDeleteMode(false);
    }

    private void render() {
        int position = scroll.getScrollY();
        heading.setText(creating ? R.string.title_collection : R.string.title_elements);
        corner.setText(creating ? "\u2715" : "\u2699");
        corner.setContentDescription(getString(creating ? R.string.cancel : R.string.settings_title));
        content.removeAllViews();
        updateStatus();
        elements();
        scroll.post(() -> scroll.scrollTo(0, position));
    }

    private void elements() {
        if (!creating) primaryButton(getString(R.string.save_apply), this::publishElements);
        label(getString(creating ? R.string.hint_collection_edit : R.string.hint_iconify), false);
        Switch master = new Switch(this);
        master.setText(R.string.master_switch);
        master.setChecked(!"false".equals(draft.get("enabled")));
        master.setOnCheckedChangeListener((view, checked) -> draft.put("enabled", Boolean.toString(checked)));
        content.addView(master);
        if (!creating) collections();
        label(getString(R.string.section_global), true);
        colorRow(GLOBAL, getString(R.string.row_global), draft.getOrDefault(GLOBAL, "accent"));
        label(getString(R.string.hint_global), false);
        section(getString(R.string.section_lockscreen), ColorSettings.Group.LOCK_CLOCK, ColorSettings.Group.LOCK_DATE,
                ColorSettings.Group.LOCK_RING, ColorSettings.Group.LOCK_FINGERPRINT, ColorSettings.Group.LOCK_UNLOCK,
                ColorSettings.Group.LOCK_PADLOCK,
                ColorSettings.Group.LOCK_SCANNING,
                ColorSettings.Group.LOCK_ALARM, ColorSettings.Group.LOCK_CHARGING);
        section(getString(R.string.section_home), ColorSettings.Group.ICONS, ColorSettings.Group.FOLDERS, ColorSettings.Group.EMOJI,
                ColorSettings.Group.NOTIFICATION_DOT, ColorSettings.Group.NAVIGATION);
        section(getString(R.string.section_shade), ColorSettings.Group.QS, ColorSettings.Group.HEADER, ColorSettings.Group.STATUS,
                ColorSettings.Group.BATTERY, ColorSettings.Group.BRIGHTNESS, ColorSettings.Group.VOLUME);
        widgets();
        if (!creating) workBadge();
        if (creating) primaryButton(getString(R.string.collection_save), this::saveCollection);
    }

    /** Launcher preference, not a colour: the last switch on the screen, after every element row. */
    private void workBadge() {
        Switch badge = new Switch(this);
        badge.setText(R.string.work_badge_hide);
        badge.setChecked("hide".equals(draft.getOrDefault(ColorSettings.WORK_BADGE, "show")));
        badge.setOnCheckedChangeListener((view, checked) ->
                draft.put(ColorSettings.WORK_BADGE, checked ? "hide" : "show"));
        content.addView(badge);
        label(getString(R.string.work_badge_hint), false);
    }

    /** Saved collections above the global colour; a card loads its settings into the draft. */
    private void collections() {
        label(getString(R.string.section_collections), true);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        android.widget.HorizontalScrollView scroller = new android.widget.HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.setClipToPadding(false);
        scroller.addView(row);
        content.addView(scroller);
        TextView note = UiKit.label(this, getString(R.string.hint_collections_empty), false);
        note.setTextSize(13);
        content.addView(note);
        badges.clear();
        app.query(() -> library().entries(), entries -> {
            if (isFinishing() || isDestroyed() || entries.isEmpty()) return;
            note.setVisibility(View.GONE);
            for (PaletteLibrary.Entry entry : entries) row.addView(collectionCard(entry));
        }, error -> { /* An unreadable library keeps the empty hint. */ });
        button(getString(R.string.collection_create), this::startCollection);
    }

    /** Card with an iOS-like round ✕ overlapping its top-right corner; a long press reveals it. */
    private View collectionCard(PaletteLibrary.Entry entry) {
        FrameLayout frame = new FrameLayout(this);
        TextView remove = new TextView(this);
        remove.setText("\u2715");
        remove.setTextSize(15);
        remove.setGravity(android.view.Gravity.CENTER);
        remove.setTextColor(UiKit.TEXT);
        remove.setContentDescription(getString(R.string.collection_delete, entry.name()));
        remove.setVisibility(deleting ? View.VISIBLE : View.INVISIBLE);
        badges.add(remove);
        remove.setClickable(true);
        remove.setFocusable(true);
        android.graphics.drawable.GradientDrawable ring = new android.graphics.drawable.GradientDrawable();
        ring.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        ring.setColor(android.graphics.Color.TRANSPARENT);
        ring.setStroke(dp(2), UiKit.TEXT);
        remove.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33ffffff), ring, null));
        // The card is a Button with the platform's elevation, so the cross needs more to stay in front.
        remove.setElevation(dp(6));
        remove.setOnClickListener(view -> confirm(getString(R.string.collection_delete_confirm, entry.name()),
                () -> deleteCollection(entry)));
        Button sample = UiKit.paletteSample(this, entry.name(), entry.document().source(), false);
        sample.setContentDescription(entry.name());
        sample.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33ffffff),
                UiKit.shape(this, UiKit.SURFACE, 16), null));
        sample.setOnClickListener(view -> {
            if (deleting) { setDeleteMode(false); return; }
            loadDraft(entry.document().settings());
        });
        sample.setOnLongClickListener(view -> {
            setDeleteMode(!deleting);
            return true;
        });
        FrameLayout.LayoutParams cardLayout = new FrameLayout.LayoutParams(dp(104), -2);
        cardLayout.gravity = android.view.Gravity.START | android.view.Gravity.BOTTOM;
        cardLayout.topMargin = dp(9);
        cardLayout.rightMargin = dp(9);
        frame.addView(sample, cardLayout);
        FrameLayout.LayoutParams badgeLayout = new FrameLayout.LayoutParams(dp(28), dp(28));
        badgeLayout.gravity = android.view.Gravity.END | android.view.Gravity.TOP;
        frame.addView(remove, badgeLayout);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-2, -2);
        layout.rightMargin = dp(10);
        frame.setLayoutParams(layout);
        return frame;
    }

    private void deleteCollection(PaletteLibrary.Entry entry) {
        app.query(() -> {
            library().delete(entry.id());
            return entry.name();
        }, name -> {
            if (isFinishing() || isDestroyed()) return;
            render();
            message(getString(R.string.collection_deleted, name));
        }, error -> message(getString(R.string.error_prefix, String.valueOf(error.getMessage()))));
    }

    /** Delete mode is transient UI: no rebuild, just the badges, and every other action clears it. */
    private void setDeleteMode(boolean on) {
        deleting = on;
        for (View badge : badges) badge.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
    }

    private void startCollection() {
        setDeleteMode(false);
        beforeCreating = new HashMap<>(draft);
        creating = true;
        render();
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    private void cancelCollection() {
        setDeleteMode(false);
        draft = new HashMap<>(beforeCreating);
        creating = false;
        render();
    }

    /** Saves the draft as a named collection; the name replaces an existing collection. */
    private void saveCollection() {
        PaletteDocument document = new PaletteDocument(validatedDraft(),
                new PaletteSource(java.util.List.of(collectionColor())));
        android.widget.EditText name = new android.widget.EditText(this);
        name.setSingleLine(true);
        name.setHint(R.string.collection_name_hint);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});
        new AlertDialog.Builder(this).setTitle(R.string.collection_save).setView(name)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (dialog, which) -> guarded(() -> {
                    String title = name.getText().toString().trim();
                    if (title.isEmpty()) throw new IllegalArgumentException(getString(R.string.collection_name_required));
                    app.query(() -> {
                        PaletteLibrary library = library();
                        var previous = library.entries().stream()
                                .filter(entry -> title.equals(entry.name())).findFirst();
                        if (previous.isPresent()) library.edit(previous.get().id(), title, document);
                        else library.add(title, document);
                        return title;
                    }, saved -> {
                        if (isFinishing() || isDestroyed()) return;
                        creating = false;
                        setDeleteMode(false);
                        render();
                        scroll.post(() -> scroll.scrollTo(0, 0));
                        message(getString(R.string.collection_saved, saved));
                    }, error -> message(getString(R.string.error_prefix, String.valueOf(error.getMessage()))));
                })).show();
    }

    /** The card colour of a new collection: what its global row would paint. */
    private int collectionColor() {
        String mode = draft.getOrDefault(GLOBAL, "accent");
        ColorSettings.ThemeRole role = ColorSettings.ThemeRole.of(mode);
        if (role != null) {
            int themed = AccentColors.role(getResources(), android.R.color.system_accent1_200, role);
            if (themed != 0) return themed;
        }
        if (!mode.equals("accent") && !mode.equals("stock")) {
            try { return ColorSettings.parseColor(mode); }
            catch (IllegalArgumentException ignored) { /* fall through to the accent */ }
        }
        return UiKit.accent(this);
    }

    private void section(String title, ColorSettings.Group... groups) {
        label(title, true);
        // Untouched rows follow the global colour, exactly as ColorSettings.from does.
        for (ColorSettings.Group group : groups) colorRow(group.key, groupTitle(group), draft.getOrDefault(group.key, "global"));
    }

    /** A row that follows the global colour shows that colour, not the accent. */
    private String followed(String mode) {
        return mode.equals("global") ? draft.getOrDefault(GLOBAL, "accent") : mode;
    }

    private void colorRow(String key, String title, String mode) {
        String shown = followed(mode);
        Button row = button(title + "\n" + modeName(shown), () -> chooseColor(key, title, mode));
        if (!shown.equals("stock")) UiKit.swatch(row, displayColor(shown));
    }

    private void widgets() {
        label(getString(R.string.section_widgets), true);
        for (WidgetKinds.Kind kind : WidgetKinds.Kind.values()) {
            colorRow(kind.key, widgetTitle(kind), WidgetKinds.mode(draft, kind));
        }
    }

    private void pointsDialog() {
        LinearLayout panel = new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), 0, dp(20), 0);
        TextView note = new TextView(this);
        note.setText(R.string.points_note);
        panel.addView(note);
        android.widget.SeekBar brightness = pointsSlider(panel, getString(R.string.points_brightness), 50, 150, PointsColors.brightness(draft));
        android.widget.SeekBar visibility = pointsSlider(panel, getString(R.string.points_visibility), 0, 60, PointsColors.visibility(draft));
        new AlertDialog.Builder(this).setTitle(R.string.points_title).setView(panel)
                .setPositiveButton(R.string.to_draft, (dialog, which) -> {
                    draft.put(PointsColors.BRIGHTNESS, Integer.toString(50 + brightness.getProgress()));
                    draft.put(PointsColors.VISIBILITY, Integer.toString(visibility.getProgress()));
                    message(getString(R.string.points_applied));
                }).setNeutralButton(R.string.reset, (dialog, which) -> {
                    draft.remove(PointsColors.BRIGHTNESS); draft.remove(PointsColors.VISIBILITY);
                    message(getString(R.string.points_reset_done));
                }).setNegativeButton(R.string.cancel, null).show();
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

    private void chooseColor(String key, String title, String mode) {
        String current = followed(mode);
        boolean all = GLOBAL.equals(key);
        boolean dots = WidgetKinds.Kind.SCREEN_TIME.key.equals(key);
        var choices = new java.util.ArrayList<String>();
        choices.add(getString(R.string.mode_theme));
        choices.add(getString(R.string.choice_own));
        if (!all) choices.add(getString(R.string.mode_stock));
        if (dots) choices.add(getString(R.string.choice_dots));
        int checked = current.equals("stock") ? (all ? 0 : 2)
                : current.equals("accent") || ColorSettings.ThemeRole.of(current) != null ? 0 : 1;
        new AlertDialog.Builder(this).setTitle(title)
                .setSingleChoiceItems(choices.toArray(new String[0]), checked, (dialog, index) -> {
                    dialog.dismiss();
                    if (index == 0) chooseTheme(key, title, current);
                    else if (index == 1) ColorEditor.show(this, key, displayColor(current));
                    else if (index == 2) { draft.put(key, "stock"); render(); }
                    else pointsDialog();
                }).setNegativeButton(R.string.cancel, null).show();
    }

    /** One circle per theme family, so the colour is visible before it is chosen. */
    private void chooseTheme(String key, String title, String current) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(8), dp(20), dp(8));
        ScrollView view = new ScrollView(this); view.addView(panel);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(title).setView(view)
                .setNegativeButton(R.string.cancel, null).create();
        ColorSettings.ThemeRole[] roles = ColorSettings.ThemeRole.values();
        String[] modes = new String[roles.length + 1];
        modes[0] = "accent";
        for (int index = 0; index < roles.length; index++) modes[index + 1] = "theme:" + roles[index].key;
        for (String mode : modes) {
            Button row = UiKit.button(this, modeName(mode), false);
            UiKit.swatch(row, displayColor(mode));
            UiKit.tab(row, mode.equals(current));
            row.setOnClickListener(chosen -> {
                if (GLOBAL.equals(key)) ColorSettings.setGlobal(draft, mode);
                else draft.put(key, mode);
                dialog.dismiss(); render();
            });
            panel.addView(row);
        }
        dialog.show();
    }

    void setDraftColor(String key, int color) {
        String mode = String.format(java.util.Locale.ROOT, "#%06x", color & 0xffffff);
        if (GLOBAL.equals(key)) ColorSettings.setGlobal(draft, mode);
        else draft.put(key, mode);
        render();
    }

    private Map<String, String> validatedDraft() {
        SettingsDocument.validate(draft);
        return new HashMap<>(draft);
    }

    private void saveLocal(Map<String, String> values) {
        SharedPreferences.Editor edit = local.edit().clear();
        values.forEach(edit::putString);
        if (!edit.commit()) throw new IllegalStateException(getString(R.string.error_local_save));
    }

    private void publishElements() {
        setDeleteMode(false);
        Map<String, String> values = validatedDraft();
        app.execute(() -> {
            saveLocal(values);
            int targets = publishRemote(values);
            if (targets == 0) return getString(R.string.saved_no_changes);
            int name = targets == ApplyTargets.LAUNCHER ? R.string.target_launcher
                    : targets == ApplyTargets.SYSTEM_UI ? R.string.target_systemui : R.string.target_both;
            return getString(R.string.saved_target, getString(name));
        });
    }

    private int publishRemote(Map<String, String> values) {
        SharedPreferences remote = app.remote();
        int targets = ApplyTargets.changed(remote.getAll(), values);
        SharedPreferences.Editor editor = remote.edit().clear();
        values.forEach(editor::putString);
        if (!editor.commit()) throw new IllegalStateException(getString(R.string.error_vector_save));
        if (targets != 0) {
            String token = java.util.UUID.randomUUID().toString();
            int user = ApplyTargets.userIdForUid(android.os.Process.myUid());
            SharedPreferences.Editor commands = app.commands().edit();
            if ((targets & ApplyTargets.LAUNCHER) != 0) commands.putString(ApplyTargets.commandKey(ApplyTargets.LAUNCHER, user), token);
            if ((targets & ApplyTargets.SYSTEM_UI) != 0) commands.putString(ApplyTargets.commandKey(ApplyTargets.SYSTEM_UI, user), token);
            if (!commands.commit()) throw new IllegalStateException(getString(R.string.error_apply_unconfirmed));
        }
        return targets;
    }


    private void updateStatus() {
        String error = getString(R.string.error_prefix, "");
        if (status != null) status.setText((app.connected() ? getString(R.string.status_connected)
                : getString(R.string.status_disconnected))
                + (app.busy.get() ? getString(R.string.status_busy) : app.result));
        if (!app.busy.get() && !app.result.equals(lastShownResult) && app.result.startsWith(error)) {
            lastShownResult = app.result;
            if (!isFinishing() && !isDestroyed()) new AlertDialog.Builder(this).setMessage(app.result)
                    .setPositiveButton(R.string.understood, null).show();
        }
    }

    void message(String text) { app.result = text; updateStatus(); }
    private TextView label(String text, boolean heading) {
        TextView view = UiKit.label(this, text, heading); content.addView(view); return view;
    }
    private Button button(String text, Action action) { return button(text, action, false); }
    private Button primaryButton(String text, Action action) { return button(text, action, true); }
    private Button button(String text, Action action, boolean primary) {
        Button button = UiKit.button(this, text, primary);
        button.setOnClickListener(view -> guarded(action)); content.addView(button); return button;
    }
    private void guarded(Action action) {
        if (app.busy.get()) { message(getString(R.string.wait_operation)); return; }
        try { action.run(); }
        catch (Exception error) { message(getString(R.string.error_prefix, String.valueOf(error.getMessage()))); }
    }
    private String modeName(String mode) {
        ColorSettings.ThemeRole role = ColorSettings.ThemeRole.of(mode);
        if (role != null) return localized("theme_", role.key, role.title);
        return switch (mode) {
            case "global", "accent" -> getString(R.string.mode_accent);
            case "stock" -> getString(R.string.mode_stock);
            default -> getString(R.string.mode_custom, mode);
        };
    }

    /** Group and widget names live in resources, so the screen follows the system language. */
    private String localized(String prefix, String key, String fallback) {
        int id = getResources().getIdentifier(prefix + key, "string", getPackageName());
        return id == 0 ? fallback : getString(id);
    }

    private String groupTitle(ColorSettings.Group group) { return localized("group_", group.key, group.title); }
    private String widgetTitle(WidgetKinds.Kind kind) { return localized("widget_", kind.key, kind.title); }

    private int displayColor(String mode) {
        ColorSettings.ThemeRole role = ColorSettings.ThemeRole.of(mode);
        if (role != null) {
            int themed = AccentColors.role(getResources(), android.R.color.system_accent1_200, role);
            if (themed != 0) return themed;
        }
        if (mode.equals("global") || mode.equals("accent") || mode.equals("stock")) return UiKit.accent(this);
        try { return ColorSettings.parseColor(mode); }
        catch (IllegalArgumentException error) { return 0xff666666; }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private interface Action { void run() throws Exception; }

    @Override protected void onSaveInstanceState(Bundle state) {
        try { state.putString("draft", SettingsDocument.encode(draft)); }
        catch (Exception ignored) { /* Invalid unsaved input must not replace saved settings. */ }
        state.putBoolean("creating", creating);
        if (creating) {
            try { state.putString("before", SettingsDocument.encode(beforeCreating)); }
            catch (Exception ignored) { /* The editor then just keeps the current draft. */ }
        }
        super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy() {
        if (app.listener == connectionChanged) app.listener = null;
        super.onDestroy();
    }
}
