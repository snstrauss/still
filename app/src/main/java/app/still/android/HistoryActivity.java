package app.still.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import app.still.History;
import app.still.History.Entry;
import app.still.Response;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static app.still.android.Ui.*;

public final class HistoryActivity extends Activity {
    private Ui ui;
    private DateTimeFormatter time;

    @Override protected void onResume() {
        super.onResume();
        ui = new Ui(this);
        time = DateTimeFormatter.ofPattern(DateFormat.is24HourFormat(this)
                ? "MMM d, yyyy · HH:mm:ss" : "MMM d, yyyy · h:mm:ss a").withZone(ZoneId.systemDefault());
        var page = ui.page();
        var heading = ui.text("Reminder history", 32, INK);
        heading.setTypeface(Typeface.SERIF);
        ui.add(page, heading, 12);
        var hint = ui.text("Loading…", 16, MUTED);
        ui.add(page, hint, 12);
        var history = new History(getFilesDir().toPath());
        new Thread(() -> {
            var entries = history.newestFirst();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                hint.setText(entries.isEmpty() ? "Posted reminders will appear here."
                        : "Tap a reminder for details. Times use your current time zone.");
                show(page, entries);
            });
        }).start();
    }

    private String outcome(Entry entry) {
        if (entry.response() == Response.KEEP) return "Keep doing this";
        if (entry.response() == Response.CHANGE) return "Do something else";
        return entry.openedAt() == null ? "Unopened" : "Opened, unanswered";
    }

    private void show(LinearLayout page, List<Entry> entries) {
        int count = Math.min(20, entries.size());
        for (Entry entry : entries.subList(0, count)) {
            var row = new Button(this);
            row.setAllCaps(false);
            row.setText(time.format(entry.post().postedAt()) + "\n"
                    + entry.post().prompt().text() + "\n" + outcome(entry));
            row.setGravity(Gravity.START);
            row.setTextSize(16);
            row.setTextColor(INK);
            row.setPadding(ui.dp(18), ui.dp(16), ui.dp(18), ui.dp(16));
            row.setBackground(ui.rounded(0xffffffff, 20));
            row.setOnClickListener(view -> details(entry));
            ui.add(page, row, 14);
        }
        if (entries.size() <= count) return;
        var earlier = new Button(this);
        earlier.setAllCaps(false);
        earlier.setText("Show earlier reminders");
        earlier.setOnClickListener(view -> {
            page.removeView(earlier);
            show(page, entries.subList(count, entries.size()));
        });
        ui.add(page, earlier, 14);
    }

    private void details(Entry entry) {
        var content = ui.column();
        content.setPadding(ui.dp(22), ui.dp(20), ui.dp(22), ui.dp(8));
        var prompt = entry.post().prompt();
        ui.add(content, ui.text(prompt.text(), 22, INK), 0);
        if (prompt.image() != null) {
            var photo = new ImageView(this);
            PromptImages.show(photo, prompt.image(), ui);
            ui.add(content, photo, 12);
        }
        ui.add(content, ui.text(new ScheduleEditor(this, ui).summary(entry.schedule()), 16, MUTED), 16);
        ui.add(content, ui.text("Posted " + time.format(entry.post().postedAt()), 16, INK), 12);
        if (entry.openedAt() != null) {
            ui.add(content, ui.text("Opened " + time.format(entry.openedAt()), 16, INK), 8);
        }
        ui.add(content, ui.text(outcome(entry), 18, ACCENT), 16);
        if (entry.respondedAt() != null) {
            ui.add(content, ui.text(time.format(entry.respondedAt()), 16, MUTED), 4);
        }
        if (entry.response() == Response.CHANGE) {
            ui.add(content, ui.text(entry.suggestions().isEmpty() ? "No suggestions" : "Suggestions", 16, MUTED), 16);
            for (var item : entry.suggestions()) {
                ui.add(content, ui.text(item.course().label + " · " + item.name(), 16, INK), 6);
            }
            ui.add(content, ui.text(entry.activity() == null ? "Activity unspecified"
                    : "Chose “" + entry.activity() + "”", 17, ACCENT), 16);
        }
        var scroll = new ScrollView(this);
        scroll.addView(content);
        new AlertDialog.Builder(this).setView(scroll).setPositiveButton("Close", null).show();
    }
}
