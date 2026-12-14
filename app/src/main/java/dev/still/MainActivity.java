package dev.still;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public final class MainActivity extends Screen {
    @Override
    protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        // Force-stop clears alarms until the user explicitly launches the app.
        if (state == null) app.restore();
    }

    @Override
    protected void onResume() {
        super.onResume();
        draw();
    }

    private void draw() {
        body.removeAllViews();
        FrameLayout cover = new FrameLayout(this);
        cover.addView(new Lake(this), FILL, FILL);
        TextView name = title("still", 51);
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 51);
        name.setPadding(dp(20), dp(3), 0, 0);
        cover.addView(name, WRAP, WRAP);
        body.addView(cover, FILL, dp(166));
        space(12);

        LinearLayout header = row();
        flex(header, title("Reminders", 30));
        Switch toggle = new Switch(this);
        toggle.setContentDescription("Reminders");
        toggle.setChecked(app.enabled());
        toggle.setMinHeight(dp(54));
        toggle.setSwitchMinWidth(dp(50));
        toggle.setOnCheckedChangeListener(
                (v, on) -> {
                    app.enable(on);
                    if (on
                            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                                    != PackageManager.PERMISSION_GRANTED)
                        requestPermissions(
                                new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1);
                    draw();
                });
        header.addView(toggle);
        header.setOnClickListener(v -> toggle.toggle());
        body.addView(header);
        if (app.enabled() && !phone.allowed()) {
            link(
                    "Notifications are off",
                    "Allow still to send reminders",
                    R.drawable.ic_bell,
                    this::notifications);
        } else if (app.enabled() && !phone.alarms.canScheduleExactAlarms()) {
            link(
                    "Allow precise timing",
                    "Android may delay or skip reminders during sleep.",
                    R.drawable.ic_bell,
                    () ->
                            startActivity(
                                    new Intent(
                                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                            Uri.parse("package:" + getPackageName()))));
        }

        space(6);
        LinearLayout window = row();
        flex(window, time(true));
        window.addView(new Space(this), dp(12), 1);
        flex(window, time(false));
        body.addView(window);
        space(14);
        LinearLayout count = row();
        flex(count, text("Per day", 18, ink));
        count.addView(step(-1));
        TextView value = text(String.valueOf(app.count()), 21, ink);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(dp(52));
        value.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        count.addView(value);
        count.addView(step(1));
        body.addView(count);
        space(12);
        int span = app.end() - app.start();
        body.addView(
                text(
                        span < app.count() * 20 && app.count() > 1
                                ? "This window is short. Fewer reminders may fit."
                                : "Times vary each day, with space between reminders.",
                        15,
                        muted));
        space(22);
        rule();
        link("Prompts", "", R.drawable.ic_prompts, () -> library("prompts"));
        rule();
        link("Dopamine menu", "", R.drawable.ic_menu, () -> library("menu"));
        rule();
        link("History", "", R.drawable.ic_history, () -> library("history"));
        rule();
        link("Notification settings", "", R.drawable.ic_bell, this::notifications);
    }

    private void library(String type) {
        startActivity(new Intent(this, LibraryActivity.class).putExtra("type", type));
    }

    private void notifications() {
        Intent settings =
                new Intent(
                        phone.notifications.areNotificationsEnabled()
                                ? Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
                                : Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        startActivity(
                settings.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())
                        .putExtra(Settings.EXTRA_CHANNEL_ID, StillApp.CHANNEL));
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        draw();
    }

    private View step(int delta) {
        View v =
                action(
                        delta < 0 ? "One fewer reminder" : "One more reminder",
                        delta < 0 ? R.drawable.ic_minus : R.drawable.ic_plus,
                        () -> {
                            app.hours(app.start(), app.end(), app.count() + delta);
                            draw();
                        });
        if (app.count() + delta < 1 || app.count() + delta > 24) {
            v.setEnabled(false);
            v.setAlpha(.35f);
        }
        return v;
    }

    private View time(boolean first) {
        int minute = first ? app.start() : app.end();
        LinearLayout pane = column();
        pane.setPadding(dp(16), dp(12), dp(10), dp(12));
        pane.addView(text(first ? "From" : "Until", 14, muted));
        pane.addView(text(clock(minute), 22, ink));
        tap(
                pane,
                tint,
                16,
                () ->
                        new TimePickerDialog(
                                        this,
                                        (picker, h, m) -> {
                                            int chosen = h * 60 + m;
                                            if ((first && chosen >= app.end())
                                                    || (!first && chosen <= app.start())) {
                                                Toast.makeText(
                                                                this,
                                                                "Choose a start before the end on"
                                                                    + " the same day.",
                                                                Toast.LENGTH_LONG)
                                                        .show();
                                                return;
                                            }
                                            app.hours(
                                                    first ? chosen : app.start(),
                                                    first ? app.end() : chosen,
                                                    app.count());
                                            draw();
                                        },
                                        minute / 60,
                                        minute % 60,
                                        android.text.format.DateFormat.is24HourFormat(this))
                                .show());
        return pane;
    }
}
