package dev.still;

import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

import org.json.JSONObject;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

abstract class Screen extends Activity {
    static final int FILL = -1, WRAP = -2;
    int paper = 0xfffaf9f2,
            ink = 0xff173d35,
            muted = 0xff536960,
            tint = 0xffe5ede3,
            pine = 0xff195344,
            line = 0xffd7dfd5,
            warning = 0xff934724;
    boolean night;
    StillApp phone;
    Still app;
    LinearLayout body;
    ScrollView scroll;
    Typeface display;

    @Override
    protected void onCreate(Bundle state) {
        night =
                (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                        == Configuration.UI_MODE_NIGHT_YES;
        if (night) {
            setTheme(android.R.style.Theme_Material_NoActionBar);
            paper = 0xff112721;
            ink = 0xffeff5e7;
            muted = 0xffb6cabe;
            tint = 0xff243e35;
            pine = 0xffa8ddbc;
            line = 0xff355246;
            warning = 0xffffbd97;
        }
        super.onCreate(state);
        phone = (StillApp) getApplication();
        app = phone.model;
        display = getResources().getFont(R.font.newsreader);
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(paper);
        scroll.setOnApplyWindowInsetsListener(
                (v, insets) -> {
                    Insets i =
                            insets.getInsets(
                                    WindowInsets.Type.systemBars()
                                            | WindowInsets.Type.displayCutout()
                                            | WindowInsets.Type.ime());
                    int margin =
                            Math.max(
                                    0,
                                    (getResources().getDisplayMetrics().widthPixels - dp(580)) / 2);
                    v.setPadding(i.left + margin, i.top, i.right + margin, i.bottom);
                    return insets;
                });
        body = column();
        body.setPadding(dp(24), dp(12), dp(24), dp(28));
        scroll.addView(body, FILL, WRAP);
        setContentView(scroll);
    }

    int dp(float x) {
        return Math.round(x * getResources().getDisplayMetrics().density);
    }

    LinearLayout column() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }

    LinearLayout row() {
        LinearLayout v = new LinearLayout(this);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    void flex(LinearLayout parent, View v) {
        parent.addView(v, new LinearLayout.LayoutParams(0, WRAP, 1));
    }

    void space(int height) {
        body.addView(new Space(this), FILL, dp(height));
    }

    void rule() {
        View v = new View(this);
        v.setBackgroundColor(line);
        body.addView(v, FILL, Math.max(1, dp(0.7f)));
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setLineSpacing(0, 1.08f);
        return t;
    }

    TextView title(String s, int size) {
        TextView t = text(s, size, ink);
        t.setTypeface(display);
        t.setLetterSpacing(-0.025f);
        t.setFontVariationSettings("'opsz' 36, 'wght' 480");
        t.setAccessibilityHeading(true);
        return t;
    }

    void heading(String s) {
        space(24);
        body.addView(title(s, 26));
        space(4);
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    void tap(View v, int color, int radius, Runnable action) {
        v.setBackground(
                new RippleDrawable(
                        ColorStateList.valueOf(0x356d9786),
                        shape(color, radius),
                        shape(Color.WHITE, radius)));
        v.setFocusable(true);
        v.setOnClickListener(x -> action.run());
    }

    Button button(String label, boolean strong, Runnable action) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextSize(17);
        b.setTextColor(strong ? paper : pine);
        b.setStateListAnimator(null);
        b.setPadding(dp(14), dp(12), dp(14), dp(12));
        b.setMinHeight(dp(54));
        b.setMinimumHeight(dp(54));
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tap(b, strong ? pine : tint, 16, action);
        return b;
    }

    // Stroked 24-unit icons share a baseline, hit area and focus treatment.
    View icon(int glyph) {
        ImageView image = new ImageView(this);
        image.setImageResource(glyph);
        image.setColorFilter(pine);
        image.setScaleType(ImageView.ScaleType.CENTER);
        return image;
    }

    View action(String name, int path, Runnable run) {
        View v = icon(path);
        v.setContentDescription(name);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        tap(v, tint, 24, run);
        return v;
    }

    void top(String heading) {
        body.addView(action("Back", R.drawable.ic_back, this::finish));
        space(20);
        body.addView(title(heading, 38));
        space(12);
    }

    void link(String label, String caption, int glyph, Runnable run) {
        LinearLayout r = row();
        if (glyph != 0) {
            r.addView(icon(glyph), dp(24), dp(24));
            r.addView(new Space(this), dp(16), 1);
        }
        LinearLayout copy = column();
        copy.addView(text(label, 18, ink));
        if (!caption.isEmpty()) copy.addView(text(caption, 14, muted));
        flex(r, copy);
        r.addView(icon(R.drawable.ic_next), dp(24), dp(24));
        r.setMinimumHeight(dp(62));
        r.setPadding(0, dp(13), 0, dp(13));
        tap(r, Color.TRANSPARENT, 10, run);
        body.addView(r);
    }

    String clock(int minutes) {
        boolean full = android.text.format.DateFormat.is24HourFormat(this);
        return LocalTime.of(minutes / 60, minutes % 60)
                .format(
                        DateTimeFormatter.ofPattern(
                                full ? "HH:mm" : "h:mm a", Locale.getDefault()));
    }

    ImageView photo(String file, int height) {
        ImageView image = new ImageView(this);
        image.setImageBitmap(phone.photo(file));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setLayoutParams(new LinearLayout.LayoutParams(FILL, dp(height)));
        image.setVisibility(file.isEmpty() ? View.GONE : View.VISIBLE);
        return image;
    }

    void edit(String type, JSONObject item) {
        startActivity(
                new Intent(this, EditorActivity.class)
                        .putExtra("type", type)
                        .putExtra("id", item == null ? null : item.optString("id")));
    }
}
