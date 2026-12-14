package dev.still;

import android.content.Intent;
import android.os.*;
import android.view.*;
import android.widget.*;

import org.json.JSONObject;

public final class PauseActivity extends Screen {
    private String id;
    private LinearLayout choices;
    private long readyAt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getData().getLastPathSegment();
        JSONObject e = state == null ? app.open(id) : app.event(id);
        if (e == null || "keep".equals(e.optString("response")) || e.has("activity")) {
            finish();
            return;
        }
        if ("change".equals(e.optString("response"))) {
            suggestions();
            return;
        }
        body.addView(action("Close", R.drawable.ic_close, this::finish));
        body.addView(new Space(this), new LinearLayout.LayoutParams(FILL, dp(24), 1));
        body.addView(photo(e.optString("image"), 200));
        space(24);
        TextView question = title(e.optString("text"), 38);
        question.setGravity(Gravity.CENTER);
        body.addView(question);
        space(10);
        TextView cue = text("Take a breath. Notice what you’re doing.", 17, muted);
        cue.setGravity(Gravity.CENTER);
        body.addView(cue);
        body.addView(new Space(this), new LinearLayout.LayoutParams(FILL, dp(36), 1));
        choices = column();
        choices.addView(button("Keep doing this", true, () -> answer(false)));
        choices.addView(new Space(this), FILL, dp(12));
        choices.addView(button("Do something else", true, () -> answer(true)));
        choices.setVisibility(View.INVISIBLE);
        body.addView(choices);
        readyAt = SystemClock.elapsedRealtime() + Still.PAUSE;
    }

    private final Runnable reveal =
            () -> {
                choices.setVisibility(View.VISIBLE);
                choices.setAlpha(0f);
                choices.animate().alpha(1f).setDuration(240).start();
                choices.announceForAccessibility("Keep doing this or do something else?");
            };

    @Override
    protected void onResume() {
        super.onResume();
        if (choices != null && choices.getVisibility() != View.VISIBLE)
            choices.postDelayed(reveal, Math.max(0, readyAt - SystemClock.elapsedRealtime()));
    }

    @Override
    protected void onPause() {
        if (choices != null) choices.removeCallbacks(reveal);
        super.onPause();
    }

    private void answer(boolean change) {
        if (SystemClock.elapsedRealtime() < readyAt || !app.respond(id, change)) return;
        if (change) suggestions();
        else finish();
    }

    private void suggestions() {
        choices = null;
        body.removeAllViews();
        scroll.scrollTo(0, 0);
        body.addView(action("Close", R.drawable.ic_close, this::finish));
        space(36);
        body.addView(title("What feels good now?", 36));
        space(18);
        for (JSONObject item : Data.items(app.event(id), "suggestions")) {
            String label = item.optString("text");
            link(
                    label,
                    Still.COURSES[item.optInt("course")],
                    0,
                    () -> {
                        app.choose(id, label, -1);
                        finish();
                    });
            rule();
        }
        space(26);
        body.addView(
                button(
                        "Enter my own activity",
                        false,
                        () ->
                                startActivityForResult(
                                        new Intent(this, EditorActivity.class)
                                                .putExtra("type", "idea")
                                                .putExtra("id", id),
                                        2)));
        space(12);
        body.addView(button("Decide later", false, this::finish));
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result == RESULT_OK) finish();
    }
}
