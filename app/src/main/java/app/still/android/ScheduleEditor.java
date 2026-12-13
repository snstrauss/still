package app.still.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.text.InputType;
import android.text.format.DateFormat;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;

import app.still.Schedule;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

import static app.still.android.Ui.*;

final class ScheduleEditor {
    private final Activity activity;
    private final Ui ui;
    private final boolean use24;
    private final DateTimeFormatter format;

    ScheduleEditor(Activity activity, Ui ui) {
        this.activity = activity;
        this.ui = ui;
        use24 = DateFormat.is24HourFormat(activity);
        format = DateTimeFormatter.ofPattern(use24 ? "HH:mm" : "h:mm a");
    }

    String summary(Schedule schedule) {
        return format.format(schedule.earliest()) + " – " + format.format(schedule.latest())
                + "   ·   " + schedule.count() + " per day";
    }

    private class TimeButton extends Button {
        LocalTime time;

        TimeButton(String label, LocalTime initial) {
            super(activity);
            time = initial;
            setAllCaps(false);
            setTextColor(ACCENT);
            setText(label + "    " + format.format(time));
            setOnClickListener(view -> new TimePickerDialog(activity, (picker, hour, minute) -> {
                time = LocalTime.of(hour, minute);
                setText(label + "    " + format.format(time));
            }, time.getHour(), time.getMinute(), use24).show());
        }
    }

    void show(Schedule current, Consumer<Schedule> save) {
        var form = ui.column();
        form.setPadding(ui.dp(20), 0, ui.dp(20), ui.dp(8));
        var earliest = new TimeButton("Earliest", current.earliest());
        var latest = new TimeButton("Latest", current.latest());
        ui.add(form, earliest, 12);
        ui.add(form, latest, 4);
        var label = ui.text("Daily reminder count", 16, INK);
        ui.add(form, label, 16);
        var count = new EditText(activity);
        count.setInputType(InputType.TYPE_CLASS_NUMBER);
        count.setSelectAllOnFocus(true);
        count.setText(String.valueOf(current.count()));
        count.setId(EditText.generateViewId());
        label.setLabelFor(count.getId());
        ui.add(form, count, 0);
        ui.add(form, ui.text("If the window is short, you may get fewer reminders to keep them spaced apart.", 14, MUTED), 6);
        var error = ui.text("", 15, 0xffa02b23);
        error.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ui.add(form, error, 6);

        var scroll = new ScrollView(activity);
        scroll.addView(form);
        var dialog = new AlertDialog.Builder(activity)
                .setTitle("Daily schedule")
                .setView(scroll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            Schedule edited;
            try {
                edited = new Schedule(earliest.time, latest.time, Integer.parseInt(count.getText().toString()));
            } catch (NumberFormatException invalid) {
                count.setError("Enter a whole number.");
                return;
            } catch (IllegalArgumentException invalid) {
                error.setText(invalid.getMessage());
                return;
            }
            save.accept(edited);
            dialog.dismiss();
        });
    }
}
