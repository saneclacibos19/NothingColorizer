package dev.astra.nothingaccenticons;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** Per-element color editor; the draft survives recreation without applying preferences. */
public final class ColorEditor extends DialogFragment {
    static final String TAG = "color_editor";
    private final float[] hsv = new float[3];
    private final SeekBar[] sliders = new SeekBar[3];
    private final TextView[] captions = new TextView[3];
    private final GradientDrawable[] tracks = new GradientDrawable[3];
    private EditText hex;
    private View sample;
    private int selected;
    private boolean updating, valid = true;

    static void show(MainActivity activity, String key, int color) {
        if (activity.getFragmentManager().findFragmentByTag(TAG) != null) return;
        ColorEditor editor = new ColorEditor();
        Bundle arguments = new Bundle(); arguments.putString("key", key); arguments.putInt("color", color);
        editor.setArguments(arguments);
        editor.show(activity.getFragmentManager(), TAG);
    }

    @Override public Dialog onCreateDialog(Bundle saved) {
        selected = saved == null ? getArguments().getInt("color") : saved.getInt("selected");
        Color.colorToHSV(selected, hsv);
        if (saved != null && saved.getFloatArray("hsv") != null) {
            System.arraycopy(saved.getFloatArray("hsv"), 0, hsv, 0, 3);
        }
        var context = getActivity();
        LinearLayout panel = new LinearLayout(context); panel.setOrientation(LinearLayout.VERTICAL);
        int padding = UiKit.dp(context, 20); panel.setPadding(padding, 0, padding, padding);
        panel.addView(UiKit.label(context, context.getString(R.string.editor_hint), false));
        sample = new View(context); sample.setId(R.id.color_sample);
        sample.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        panel.addView(sample, new LinearLayout.LayoutParams(-1, UiKit.dp(context, 64)));
        String[] names = {context.getString(R.string.editor_hue), context.getString(R.string.editor_saturation),
                context.getString(R.string.editor_value)};
        int[] ids = {R.id.color_hue, R.id.color_saturation, R.id.color_value};
        for (int index = 0; index < 3; index++) {
            final int component = index;
            LinearLayout row = new LinearLayout(context);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            captions[index] = UiKit.label(context, names[index], false);
            captions[index].setLabelFor(ids[index]);
            row.addView(captions[index], new LinearLayout.LayoutParams(0, -2, 1));
            for (int delta : new int[]{-1, 1}) {
                Button step = UiKit.button(context, delta < 0 ? "−" : "+", false);
                step.setContentDescription(context.getString(
                        delta < 0 ? R.string.editor_decrease : R.string.editor_increase, names[index]));
                step.setMinWidth(0); step.setPadding(0, 0, 0, 0);
                step.setOnClickListener(view -> sliders[component].setProgress(sliders[component].getProgress() + delta));
                LinearLayout.LayoutParams stepLayout = new LinearLayout.LayoutParams(UiKit.dp(context, 48), UiKit.dp(context, 48));
                stepLayout.leftMargin = UiKit.dp(context, 4);
                row.addView(step, stepLayout);
            }
            panel.addView(row);
            SeekBar slider = new SeekBar(context); sliders[index] = slider;
            slider.setSaveEnabled(false);
            slider.setId(ids[index]); slider.setContentDescription(names[index]);
            slider.setMax(index == 0 ? 359 : 100);
            tracks[index] = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{Color.BLACK, Color.WHITE});
            tracks[index].setCornerRadius(UiKit.dp(context, 4));
            slider.setProgressTintList(null); slider.setProgressBackgroundTintList(null);
            slider.setProgressDrawable(tracks[index]);
            slider.setMinHeight(UiKit.dp(context, 8)); slider.setMaxHeight(UiKit.dp(context, 8));
            panel.addView(slider, new LinearLayout.LayoutParams(-1, UiKit.dp(context, 48)));
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar view, int value, boolean fromUser) {
                    if (updating) return;
                    hsv[component] = component == 0 ? value : value / 100f;
                    selected = Color.HSVToColor(hsv);
                    refresh(true);
                }
                @Override public void onStartTrackingTouch(SeekBar view) { }
                @Override public void onStopTrackingTouch(SeekBar view) { }
            });
        }
        TextView label = UiKit.label(context, "HEX · #RRGGBB", false); label.setLabelFor(R.id.color_hex);
        panel.addView(label);
        hex = new EditText(context); hex.setId(R.id.color_hex);
        hex.setSaveEnabled(false);
        hex.setTextColor(UiKit.TEXT); hex.setSingleLine(true);
        hex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        hex.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        hex.setMinHeight(UiKit.dp(context, 48));
        panel.addView(hex, new LinearLayout.LayoutParams(-1, -2));
        hex.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable value) {
                if (updating) return;
                try {
                    selected = ColorSettings.parseColor(value.toString()); valid = true;
                    Color.colorToHSV(selected, hsv); refresh(false);
                } catch (IllegalArgumentException error) { valid = false; }
                validation();
            }
        });
        refresh(true);
        if (saved != null && !saved.getString("hex", "").contentEquals(hex.getText())) {
            hex.setText(saved.getString("hex", ""));
        }
        ScrollView scroll = new ScrollView(context); scroll.addView(panel);
        return new AlertDialog.Builder(context).setTitle(R.string.editor_title).setView(scroll)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.to_draft, (dialog, which) -> {
                    if (valid && getActivity() instanceof MainActivity activity) {
                        activity.setDraftColor(getArguments().getString("key"), selected);
                    }
                }).create();
    }

    private void refresh(boolean writeHex) {
        updating = true;
        try {
            String value = String.format(Locale.ROOT, "#%06x", selected & 0xffffff);
            sample.setBackground(UiKit.shape(getActivity(), selected, 16));
            sample.setContentDescription(getString(R.string.editor_sample, value));
            tracks[0].setColors(new int[]{Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED});
            tracks[1].setColors(new int[]{Color.HSVToColor(new float[]{hsv[0], 0, hsv[2]}),
                    Color.HSVToColor(new float[]{hsv[0], 1, hsv[2]})});
            tracks[2].setColors(new int[]{Color.BLACK, Color.HSVToColor(new float[]{hsv[0], hsv[1], 1})});
            String[] names = {getString(R.string.editor_hue), getString(R.string.editor_saturation),
                    getString(R.string.editor_value)};
            for (int i = 0; i < 3; i++) {
                int progress = Math.min(sliders[i].getMax(), Math.round(i == 0 ? hsv[i] : hsv[i] * 100));
                sliders[i].setProgress(progress);
                captions[i].setText(names[i] + " · " + progress + (i == 0 ? "°" : "%"));
            }
            if (writeHex) { hex.setText(value); valid = true; }
        } finally { updating = false; }
        validation();
    }

    private void validation() {
        hex.setError(valid ? null : getString(R.string.editor_hex_invalid));
        if (getDialog() instanceof AlertDialog dialog && dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(valid);
        }
    }

    @Override public void onStart() { super.onStart(); validation(); }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("selected", selected); state.putFloatArray("hsv", hsv.clone());
        state.putString("hex", hex.getText().toString());
    }
}
