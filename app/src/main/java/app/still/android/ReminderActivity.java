package app.still.android;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.Layout;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.still.R;
import app.still.Reminder;
import app.still.Response;

import java.util.UUID;

import static app.still.android.Ui.*;

public final class ReminderActivity extends Activity {
    private Ui ui;
    private Reminder reminder;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        UUID id = UUID.fromString(getIntent().getAction());
        reminder = new AndroidDelivery(this).reminders().open(id);
        if (reminder == null) {
            finish();
            return;
        }

        ui = new Ui(this);
        LinearLayout page = ui.page();
        Button close = new Button(this, null, android.R.attr.borderlessButtonStyle);
        close.setText("Close");
        close.setAllCaps(false);
        close.setTextColor(ACCENT);
        close.setOnClickListener(view -> finish());
        var end = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, ui.dp(48));
        end.gravity = Gravity.END;
        page.addView(close, end);

        TextView cue = ui.text("Notice what you’re doing right now.", 17, MUTED);
        cue.setGravity(Gravity.CENTER);
        ui.add(page, cue, 32);
        ui.add(page, promptCard(), 24);

        LinearLayout choices = ui.column();
        choices.setVisibility(View.INVISIBLE);
        ui.add(choices, choice("Keep doing this", Response.KEEP), 0);
        ui.add(choices, choice("Do something else", Response.CHANGE), 12);
        ui.add(page, choices, 32);
        choices.postDelayed(() -> choices.setVisibility(View.VISIBLE), reminder.pauseMillis());
    }

    private LinearLayout promptCard() {
        LinearLayout card = ui.column();
        card.setBackground(ui.rounded(0xfff7ebd6, 28));
        card.setClipToOutline(true);
        TextView prompt = ui.text(reminder.post().prompt(), 32, INK);
        prompt.setTypeface(Typeface.SERIF);
        prompt.setGravity(Gravity.CENTER);
        prompt.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        prompt.setPadding(ui.dp(22), 0, ui.dp(22), 0);
        ui.add(card, prompt, 44);
        ImageView lake = new ImageView(this);
        lake.setImageResource(R.drawable.lake);
        lake.setAdjustViewBounds(true);
        lake.setScaleType(ImageView.ScaleType.FIT_XY);
        ui.add(card, lake, 8);
        return card;
    }

    private Button choice(String label, Response response) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextSize(17);
        button.setTextColor(0xffffffff);
        button.setMinHeight(ui.dp(56));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x35ffffff),
                ui.rounded(ACCENT, 28), null));
        button.setOnClickListener(view -> {
            if (!reminder.respond(response)) return;
            if (response == Response.CHANGE) {
                startActivity(new Intent(this, MenuActivity.class).setAction(reminder.post().id().toString()));
            }
            finish();
        });
        return button;
    }
}
