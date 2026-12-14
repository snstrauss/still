package dev.still;

import android.app.AlertDialog;
import android.widget.*;

import org.json.JSONObject;

import java.time.*;
import java.time.format.*;
import java.util.*;

public final class LibraryActivity extends Screen {
    private int limit = 30;

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        body.removeAllViews();
        String type = getIntent().getStringExtra("type");
        switch (type) {
            case "prompts" -> {
                top("Prompts");
                body.addView(
                        text(
                                "Reminders shuffle these questions. Tap one to edit it or add a"
                                    + " photo.",
                                16,
                                muted));
                space(22);
                body.addView(button("Add prompt", true, () -> edit(type, null)));
                for (JSONObject item : app.prompts()) {
                    space(12);
                    ImageView image = photo(item.optString("image"), 148);
                    image.setOnClickListener(v -> edit(type, item));
                    body.addView(image);
                    link(item.optString("text"), "", 0, () -> edit(type, item));
                    rule();
                }
            }
            case "menu" -> {
                top("Dopamine menu");
                body.addView(
                        text(
                                "When you choose a change, still will suggest activities from here."
                                    + " You decide what belongs in each course.",
                                16,
                                muted));
                space(22);
                body.addView(button("Add activity", true, () -> edit(type, null)));
                for (int i = 0; i < Still.COURSES.length; i++) {
                    heading(Still.COURSES[i]);
                    boolean empty = true;
                    for (JSONObject item : app.menu()) {
                        if (item.optInt("course") != i) continue;
                        empty = false;
                        link(item.optString("text"), "", 0, () -> edit(type, item));
                        rule();
                    }
                    if (empty) body.addView(text("No activities yet", 16, muted));
                }
            }
            case "history" -> history();
        }
    }

    private String stamp(JSONObject e, String key) {
        ZonedDateTime t =
                Instant.ofEpochMilli(e.optLong(key)).atZone(ZoneId.of(e.optString("zone")));
        return t.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
                + "  ·  "
                + clock(t.getHour() * 60 + t.getMinute());
    }

    private String outcome(JSONObject e) {
        return switch (e.optString("response")) {
            case "keep" -> "Keep doing this";
            case "change" -> "Do something else";
            default -> e.has("opened") ? "Opened, no response" : "Unopened";
        };
    }

    private void history() {
        top("History");
        List<JSONObject> entries = app.history(limit + 1);
        if (entries.isEmpty()) {
            body.addView(
                    text(
                            "Once a reminder arrives, you’ll see it here, even if you leave it"
                                + " unopened.",
                            17,
                            muted));
        }
        for (int i = 0; i < Math.min(limit, entries.size()); i++) {
            JSONObject e = entries.get(i);
            link(e.optString("text"), stamp(e, "posted") + "\n" + outcome(e), 0, () -> detail(e));
            rule();
        }
        if (entries.size() > limit) {
            space(12);
            body.addView(
                    button(
                            "Show earlier reminders",
                            false,
                            () -> {
                                limit += 30;
                                render();
                            }));
        }
    }

    private void detail(JSONObject e) {
        StringBuilder info = new StringBuilder(outcome(e));
        if (e.has("activity")) info.append("\n").append(e.optString("activity"));
        info.append("\n\nPosted ").append(stamp(e, "posted"));
        if (e.has("opened")) info.append("\nOpened ").append(stamp(e, "opened"));
        if (e.has("answered")) info.append("\nAnswered ").append(stamp(e, "answered"));
        info.append("\n").append(e.optString("zone"));
        info.append("\n\n")
                .append(e.optInt("count"))
                .append(" per day\n")
                .append(clock(e.optInt("start")))
                .append(" – ")
                .append(clock(e.optInt("end")));
        if (!Data.items(e, "suggestions").isEmpty()) {
            info.append("\n\nSuggestions");
            for (JSONObject item : Data.items(e, "suggestions"))
                info.append("\n")
                        .append(Still.COURSES[item.optInt("course")])
                        .append(" · ")
                        .append(item.optString("text"));
        }
        LinearLayout content = column();
        content.setPadding(dp(24), dp(12), dp(24), dp(16));
        content.addView(photo(e.optString("image"), 140));
        content.addView(text(info.toString(), 16, ink));
        ScrollView scroller = new ScrollView(this);
        scroller.addView(content);
        new AlertDialog.Builder(this)
                .setTitle(e.optString("text"))
                .setView(scroller)
                .setPositiveButton("Done", null)
                .show();
    }
}
