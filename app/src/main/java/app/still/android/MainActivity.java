package app.still.android;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import app.still.Prompt;
import app.still.Prompts;
import app.still.Reminders;

import static app.still.android.Ui.*;

public final class MainActivity extends Activity {
    private static final int NOTIFICATIONS = 1;
    private static final int ACCESS = 2;
    private AndroidDelivery delivery;
    private Reminders reminders;
    private Ui ui;
    private Switch toggle;
    private TextView preview;
    private ImageView photo;
    private Button editPrompts;
    private TextView summary;
    private ScheduleEditor editor;
    private TextView schedule;
    private Button permissions;
    private boolean notificationDenied;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        notificationDenied = state != null && state.getBoolean("notificationDenied");
        delivery = new AndroidDelivery(this);
        reminders = delivery.reminders();
        ui = new Ui(this);
        LinearLayout page = ui.page();

        TextView wordmark = ui.text("still", 43, INK);
        wordmark.setTypeface(Typeface.SERIF, Typeface.ITALIC);
        wordmark.setLetterSpacing(-0.055f);
        ui.add(page, wordmark, 0);
        ui.add(page, promptCard(), 20);

        LinearLayout settings = ui.column();
        settings.setBackground(ui.rounded(0xffffffff, 24));
        settings.setPadding(ui.dp(20), ui.dp(12), ui.dp(20), ui.dp(20));
        toggle = new Switch(this);
        toggle.setText("Reminders");
        toggle.setTextSize(20);
        toggle.setTextColor(INK);
        toggle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        toggle.setMinHeight(ui.dp(48));
        toggle.setOnCheckedChangeListener((view, checked) -> {
            if (checked == reminders.enabled()) return; // Programmatic refresh
            if (checked) enable();
            else reminders.setEnabled(false);
            refresh();
        });
        ui.add(settings, toggle, 0);
        summary = ui.text("", 15, MUTED);
        ui.add(settings, summary, 2);
        editor = new ScheduleEditor(this, ui);
        schedule = ui.text("", 17, INK);
        ui.add(settings, schedule, 20);
        Button edit = new Button(this);
        edit.setText("Edit schedule");
        edit.setAllCaps(false);
        edit.setTextColor(ACCENT);
        edit.setBackground(ui.rounded(0xffe7f1eb, 18));
        edit.setOnClickListener(view -> editor.show(reminders.schedule(), changed -> {
            reminders.saveSchedule(changed);
            refresh();
        }));
        ui.add(settings, edit, 12);
        permissions = new Button(this);
        permissions.setAllCaps(false);
        permissions.setTextColor(ACCENT);
        permissions.setOnClickListener(view -> {
            if (reminders.enabled() && !delivery.alarmsAllowed()) enable();
            else openNotificationSettings();
        });
        ui.add(settings, permissions, 12);
        ui.add(page, settings, 18);

        Button menu = new Button(this);
        menu.setText("Dopamine menu");
        menu.setAllCaps(false);
        menu.setTextSize(17);
        menu.setTextColor(ACCENT);
        menu.setBackground(ui.rounded(0xffe7f1eb, 24));
        menu.setMinHeight(ui.dp(56));
        menu.setOnClickListener(view -> startActivity(new Intent(this, MenuActivity.class)));
        ui.add(page, menu, 18);
    }

    private LinearLayout promptCard() {
        var card = ui.column();
        card.setBackground(ui.rounded(0xfff7ebd6, 28));
        card.setClipToOutline(true);
        TextView label = ui.text("YOUR PROMPT", 12, 0xff73613f);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setLetterSpacing(0.16f);
        label.setGravity(Gravity.CENTER);
        ui.add(card, label, 32);
        preview = ui.text("", 29, INK);
        preview.setTypeface(Typeface.SERIF);
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(ui.dp(22), 0, ui.dp(22), 0);
        preview.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);
        ui.add(card, preview, 16);
        editPrompts = new Button(this, null, android.R.attr.borderlessButtonStyle);
        editPrompts.setAllCaps(false);
        editPrompts.setTextColor(ACCENT);
        ui.add(card, editPrompts, 8);
        photo = new ImageView(this);
        ui.add(card, photo, 0);
        return card;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("notificationDenied", notificationDenied);
    }

    @Override protected void onResume() {
        super.onResume();
        reminders = delivery.reminders();
        reminders.recover();
        var prompts = new Prompts(getFilesDir().toPath()).all();
        preview.setText(prompts.get(0).text());
        PromptImages.show(photo, prompts.get(0).image(), ui);
        editPrompts.setText(prompts.size() == 1 ? "Edit prompts" : "Edit prompts (" + prompts.size() + ")");
        editPrompts.setOnClickListener(view -> new AlertDialog.Builder(this)
                .setTitle("Edit prompts")
                .setItems(prompts.stream().map(Prompt::text).toArray(String[]::new),
                        (dialog, index) -> startActivity(new Intent(this, PromptActivity.class)
                                .putExtra("index", index)))
                .setPositiveButton("Add prompt", (dialog, which) ->
                        startActivity(new Intent(this, PromptActivity.class)))
                .setNegativeButton("Cancel", null)
                .show());
        refresh();
    }

    private void refresh() {
        boolean enabled = reminders.enabled();
        if (delivery.notificationsAllowed()) notificationDenied = false;
        boolean needsAlarms = enabled && !delivery.alarmsAllowed();
        toggle.setChecked(enabled);
        schedule.setText(editor.summary(reminders.schedule()));
        summary.setText(enabled ? "A quiet moment to check in." : "Turn on when you’re ready.");
        if (notificationDenied || (enabled && !delivery.notificationsAllowed())) {
            summary.setText("Allow notifications to receive reminders.");
        } else if (needsAlarms) {
            summary.setText("Allow alarms to resume reminders.");
        }
        permissions.setText(needsAlarms ? "Restore access" : "Notification settings");
        permissions.setVisibility(enabled || notificationDenied ? Button.VISIBLE : Button.GONE);
    }

    private void enable() {
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATIONS);
        } else if (!delivery.notificationsAllowed()) {
            openNotificationSettings();
        } else if (!delivery.alarmsAllowed()) {
            new AlertDialog.Builder(this)
                    .setTitle("Allow alarms & reminders")
                    .setMessage("Give still access to schedule reminders while your phone is asleep.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Open settings", (dialog, which) -> startActivityForResult(
                            new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:" + getPackageName())), ACCESS))
                    .show();
        } else {
            if (!reminders.enabled()) reminders.setEnabled(true);
            refresh();
        }
    }

    @Override public void onRequestPermissionsResult(int request, String[] names, int[] results) {
        super.onRequestPermissionsResult(request, names, results);
        if (request != NOTIFICATIONS) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            enable();
        } else {
            notificationDenied = true;
            refresh();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == ACCESS && delivery.alarmsAllowed()) enable();
    }

    private void openNotificationSettings() {
        if (!getSystemService(android.app.NotificationManager.class).areNotificationsEnabled()) {
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
            return;
        }
        startActivity(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())
                .putExtra(Settings.EXTRA_CHANNEL_ID, AndroidDelivery.CHANNEL));
    }
}
