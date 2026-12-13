package app.still.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;

import app.still.History;
import app.still.Menu;
import app.still.Menu.Course;
import app.still.Menu.Item;

import java.util.UUID;

import static app.still.android.Ui.*;

public final class MenuActivity extends Activity {
    private Ui ui;
    private Menu menu;
    private UUID reminderId;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new Ui(this);
        menu = new Menu(getFilesDir().toPath());
        String action = getIntent().getAction();
        if (action != null) reminderId = UUID.fromString(action);
    }

    @Override protected void onResume() {
        super.onResume();
        if (reminderId == null) showMenu();
        else showSuggestions();
    }

    private LinearLayout page(String title) {
        var page = ui.page();
        var heading = ui.text(title, 32, INK);
        heading.setTypeface(Typeface.SERIF);
        ui.add(page, heading, 12);
        return page;
    }

    private Button button(String text, int color, View.OnClickListener click) {
        var button = new Button(this);
        button.setAllCaps(false);
        button.setMinHeight(ui.dp(56));
        button.setText(text);
        button.setTextSize(17);
        button.setTextColor(color == ACCENT ? 0xffffffff : INK);
        button.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(12));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x25216453),
                ui.rounded(color, 22), null));
        button.setOnClickListener(click);
        return button;
    }

    private void showMenu() {
        var page = page("Dopamine menu");
        var items = menu.items();
        ui.add(page, ui.text(items.isEmpty()
                ? "Add activities to get suggestions when you choose to do something else."
                : "Tap an activity to edit it or change its course.", 16, MUTED), 12);
        ui.add(page, button("Add activity", ACCENT, view -> edit(null)), 22);
        Course current = null;
        for (Item item : items) {
            if (item.course() != current) {
                current = item.course();
                ui.add(page, ui.text(current.label, 18, ACCENT), 24);
            }
            Button row = button(item.name(), 0xffffffff, view -> edit(item));
            row.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            ui.add(page, row, 8);
        }
        ui.add(page, button("Done", 0xffe7f1eb, view -> finish()), 24);
    }

    private void showSuggestions() {
        var page = page("What’s next?");
        var offered = new History(getFilesDir().toPath()).suggestions(reminderId);
        if (offered.isEmpty()) {
            ui.add(page, ui.text("Name an activity now or decide later.", 16, MUTED), 12);
        }
        for (Item item : offered) {
            ui.add(page, ui.text(item.course().label, 16, ACCENT), 20);
            ui.add(page, button(item.name(), 0xfff7ebd6, view -> {
                menu.choose(reminderId, item);
                finish();
            }), 6);
        }
        ui.add(page, button("Enter my own activity", ACCENT, view -> edit(null)), 28);
        ui.add(page, button("Leave unspecified", 0xffe7f1eb, view -> finish()), 12);
    }

    private void edit(Item original) {
        boolean oneOff = reminderId != null;
        var form = ui.column();
        form.setPadding(ui.dp(20), ui.dp(12), ui.dp(20), 0);
        var name = new EditText(this);
        name.setHint("Activity name");
        name.setSingleLine(true);
        if (original != null) {
            name.setText(original.name());
            name.setSelection(name.length());
        }
        ui.add(form, name, 0);
        var courses = new RadioGroup(this);
        for (Course course : Course.values()) {
            var option = new RadioButton(this);
            option.setId(View.generateViewId());
            option.setText(course.label);
            option.setTag(course);
            option.setMinHeight(ui.dp(48));
            courses.addView(option);
            if (course == (original == null ? Course.SNACK : original.course())) option.setChecked(true);
        }
        if (oneOff) {
            var save = new CheckBox(this);
            save.setText("Save to dopamine menu");
            save.setMinHeight(ui.dp(48));
            courses.setVisibility(View.GONE);
            save.setOnCheckedChangeListener((view, checked) ->
                    courses.setVisibility(checked ? View.VISIBLE : View.GONE));
            ui.add(form, save, 8);
        }
        ui.add(form, courses, 8);
        var scroll = new ScrollView(this);
        scroll.addView(form);
        var dialog = new AlertDialog.Builder(this)
                .setTitle(oneOff ? "My activity" : original == null ? "Add activity" : "Edit activity")
                .setView(scroll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(oneOff ? "Choose" : "Save", null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String text = name.getText().toString().strip();
            if (text.isEmpty()) {
                name.setError("Enter an activity");
                return;
            }
            Course course = (Course) courses.findViewById(courses.getCheckedRadioButtonId()).getTag();
            if (oneOff) {
                Course saveTo = courses.getVisibility() == View.VISIBLE ? course : null;
                if (menu.oneOff(reminderId, text, saveTo)) {
                    dialog.dismiss();
                    finish();
                } else {
                    name.setError("Already on the menu. Uncheck Save or use a different name.");
                }
            } else if (menu.save(original, new Item(text, course))) {
                dialog.dismiss();
                showMenu();
            } else {
                name.setError("That activity is already on the menu");
            }
        });
    }
}
