package app.still.android;

import android.app.Activity;
import android.graphics.Typeface;
import android.text.Layout;
import android.view.Gravity;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import static android.view.ViewGroup.LayoutParams.*;

/** Shared typography, spacing and edge-to-edge layout for still. */
public final class Ui {
    public static final int INK = 0xff183e36;
    public static final int MUTED = 0xff536760;
    public static final int ACCENT = 0xff216453;

    private final Activity activity;

    public Ui(Activity activity) {
        this.activity = activity;
    }

    public int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    public LinearLayout page() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            var safe = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        LinearLayout content = column();
        content.setPadding(dp(22), dp(24), dp(22), dp(32));
        scroll.addView(content, MATCH_PARENT, WRAP_CONTENT);
        activity.setContentView(scroll);
        return content;
    }

    public LinearLayout column() {
        var layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    LinearLayout promptCard() {
        var card = column();
        card.setBackground(rounded(0xfff7ebd6, 28));
        card.setClipToOutline(true);
        return card;
    }

    TextView promptText(String value, int sp) {
        TextView prompt = text(value, sp, INK);
        prompt.setTypeface(Typeface.SERIF);
        prompt.setGravity(Gravity.CENTER);
        prompt.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        prompt.setPadding(dp(22), 0, dp(22), 0);
        return prompt;
    }

    public TextView text(String value, int sp, int color) {
        TextView label = new TextView(activity);
        label.setText(value);
        label.setTextSize(sp);
        label.setTextColor(color);
        label.setIncludeFontPadding(false);
        return label;
    }

    public GradientDrawable rounded(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    public void add(LinearLayout parent, View child, int gap) {
        var params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.topMargin = dp(gap);
        parent.addView(child, params);
    }
}
