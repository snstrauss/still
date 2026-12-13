package app.still.android;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import app.still.Prompt;
import app.still.Prompts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

import static app.still.android.Ui.*;

public final class PromptActivity extends Activity {
    private static final int PICK_PHOTO = 1;
    private Prompts prompts;
    private EditText text;
    private ImageView preview;
    private Button choose;
    private Button remove;
    private Button save;
    private UUID image;
    private Uri selected;
    private byte[] copy;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prompts = new Prompts(getFilesDir().toPath());
        int index = getIntent().getIntExtra("index", -1);
        Prompt original = index < 0 ? null : prompts.all().get(index);

        Ui ui = new Ui(this);
        var page = ui.page();
        var title = ui.text(original == null ? "New prompt" : "Edit prompt", 34, INK);
        title.setTypeface(Typeface.SERIF);
        ui.add(page, title, 0);
        ui.add(page, ui.text("Keep it short so it fits in a notification.", 16, MUTED), 12);
        text = new EditText(this);
        text.setHint("What do you want to ask yourself?");
        text.setTextColor(INK);
        text.setTextSize(21);
        text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        text.setMinLines(2);
        if (original != null) {
            text.setText(original.text());
            image = original.image();
        }
        if (state != null) {
            text.setText(state.getString("text"));
            if (state.getBoolean("removed")) image = null;
            selected = state.getParcelable("selected", Uri.class);
        }
        ui.add(page, text, 20);
        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setMaxHeight(ui.dp(220));
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        ui.add(page, preview, 20);

        choose = button("", view -> startActivityForResult(
                new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"), PICK_PHOTO));
        ui.add(page, choose, 8);
        remove = button("Remove image", view -> {
            selected = null;
            image = null;
            copy = null;
            show(null);
        });
        ui.add(page, remove, 0);
        save = button("Save prompt", view -> save(index));
        save.setBackground(ui.rounded(ACCENT, 26));
        save.setTextColor(0xffffffff);
        ui.add(page, save, 24);
        ui.add(page, button("Cancel", view -> finish()), 4);
        show(PromptImages.load(this, image));
        if (selected != null) importPhoto(selected);
    }

    private Button button(String label, View.OnClickListener action) {
        Button button = new Button(this, null, android.R.attr.borderlessButtonStyle);
        button.setAllCaps(false);
        button.setTextColor(ACCENT);
        button.setText(label);
        button.setOnClickListener(action);
        return button;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("text", text.getText().toString());
        state.putBoolean("removed", image == null);
        state.putParcelable("selected", selected);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_PHOTO && result == RESULT_OK && data != null && data.getData() != null) {
            importPhoto(data.getData());
        }
    }

    private void show(Bitmap bitmap) {
        preview.setImageBitmap(bitmap);
        preview.setVisibility(bitmap == null ? View.GONE : View.VISIBLE);
        remove.setVisibility(preview.getVisibility());
        choose.setText(bitmap == null ? "Choose image" : "Change image");
    }

    private void importPhoto(Uri uri) {
        selected = uri;
        save.setEnabled(false);
        choose.setEnabled(false);
        remove.setEnabled(false);
        choose.setText("Loading image…");
        new Thread(() -> {
            try {
                Bitmap photo = PromptImages.decode(this, uri);
                var bytes = new ByteArrayOutputStream();
                if (!photo.compress(Bitmap.CompressFormat.WEBP_LOSSY, 90, bytes)) throw new IOException();
                copy = bytes.toByteArray();
                runOnUiThread(() -> show(photo));
            } catch (IOException | RuntimeException error) {
                runOnUiThread(() -> {
                    selected = null;
                    copy = null;
                    show(PromptImages.load(this, image));
                    Toast.makeText(this, "Couldn’t open that image.", Toast.LENGTH_LONG).show();
                });
            } finally {
                runOnUiThread(() -> {
                    save.setEnabled(true);
                    choose.setEnabled(true);
                    remove.setEnabled(true);
                });
            }
        }).start();
    }

    private void save(int index) {
        try {
            var prompt = new Prompt(text.getText().toString(), image);
            if (copy != null) prompt = new Prompt(prompt.text(), prompts.saveImage(copy));
            if (index < 0) prompts.add(prompt);
            else prompts.edit(index, prompt);
            finish();
        } catch (IllegalArgumentException error) {
            text.setError(error.getMessage());
        } catch (IOException | java.io.UncheckedIOException error) {
            Toast.makeText(this, "Couldn’t save the prompt. Check storage space.", Toast.LENGTH_LONG).show();
        }
    }
}
