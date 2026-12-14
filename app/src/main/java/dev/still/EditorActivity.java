package dev.still;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.*;
import android.view.*;
import android.widget.*;

import org.json.JSONObject;

import java.io.*;
import java.util.UUID;

public final class EditorActivity extends Screen {
    private String type, id, file;
    private boolean prompt, oneOff;
    private EditText input;
    private RadioGroup courses;
    private static final int[] COURSE_IDS = {R.id.snack, R.id.main_course, R.id.dessert};
    private CheckBox saveToMenu;
    private ImageView preview;
    private Button removePhoto;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        type = getIntent().getStringExtra("type");
        id = getIntent().getStringExtra("id");
        prompt = type.equals("prompts");
        oneOff = type.equals("idea");
        JSONObject original = new JSONObject();
        if (!oneOff && id != null)
            for (JSONObject e : prompt ? app.prompts() : app.menu())
                if (id.equals(e.optString("id"))) original = e;
        file = state == null ? original.optString("image") : state.getString("file", "");
        top(
                oneOff
                        ? "Your own idea"
                        : (id == null ? "Add " : "Edit ") + (prompt ? "prompt" : "activity"));
        input = new EditText(this);
        input.setId(R.id.entry);
        input.setHint(prompt ? "What would you like to ask?" : "Activity name");
        input.setTextSize(20);
        input.setTextColor(ink);
        input.setHintTextColor(muted);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(prompt ? 120 : 80)});
        input.setText(original.optString("text"));
        input.setMinHeight(dp(60));
        body.addView(input);
        space(18);
        if (prompt) {
            preview = photo(file, 176);
            body.addView(preview);
            space(8);
            body.addView(
                    button(
                            "Choose photo",
                            false,
                            () ->
                                    startActivityForResult(
                                            new Intent(MediaStore.ACTION_PICK_IMAGES)
                                                    .setType("image/*"),
                                            1)));
            space(8);
            removePhoto =
                    button(
                            "Remove photo",
                            false,
                            () -> {
                                file = "";
                                preview.setVisibility(View.GONE);
                                removePhoto.setVisibility(View.GONE);
                            });
            removePhoto.setVisibility(file.isEmpty() ? View.GONE : View.VISIBLE);
            body.addView(removePhoto);
        } else {
            courses = new RadioGroup(this);
            if (oneOff) {
                saveToMenu = new CheckBox(this);
                saveToMenu.setId(R.id.save_to_menu);
                saveToMenu.setText(R.string.save_to_menu);
                saveToMenu.setMinHeight(dp(50));
                saveToMenu.setTextSize(17);
                saveToMenu.setOnCheckedChangeListener(
                        (v, on) -> courses.setVisibility(on ? View.VISIBLE : View.GONE));
                body.addView(saveToMenu);
                courses.setVisibility(View.GONE);
            } else body.addView(text("Course", 16, muted));
            for (int i = 0; i < Still.COURSES.length; i++) {
                RadioButton radio = new RadioButton(this);
                radio.setId(COURSE_IDS[i]);
                radio.setText(Still.COURSES[i]);
                radio.setTextSize(18);
                radio.setMinHeight(dp(52));
                courses.addView(radio);
            }
            courses.check(COURSE_IDS[original.optInt("course")]);
            body.addView(courses);
        }
        space(26);
        body.addView(button(oneOff ? "Choose activity" : "Save", true, this::save));
        if (!oneOff && id != null && (!prompt || app.prompts().size() > 1)) {
            space(12);
            Button delete =
                    button(
                            prompt ? "Delete prompt" : "Delete activity",
                            false,
                            () ->
                                    new AlertDialog.Builder(this)
                                            .setTitle(
                                                    prompt
                                                            ? "Delete this prompt?"
                                                            : "Delete this activity?")
                                            .setMessage(
                                                    "Past reminders will keep their original"
                                                        + " details.")
                                            .setNegativeButton("Cancel", null)
                                            .setPositiveButton(
                                                    "Delete",
                                                    (d, w) -> {
                                                        app.remove(type, id);
                                                        finish();
                                                    })
                                            .show());
            delete.setTextColor(warning);
            body.addView(delete);
        }
    }

    private void save() {
        String name = input.getText().toString().trim();
        try {
            if (prompt) {
                if (!file.isEmpty()) {
                    File saved = new File(getFilesDir(), file);
                    if (!saved.exists() && !new File(getCacheDir(), file).renameTo(saved))
                        throw new IllegalArgumentException("Please choose the photo again.");
                }
                app.editPrompt(id, name, file);
            } else {
                int course =
                        courses.indexOfChild(
                                courses.findViewById(courses.getCheckedRadioButtonId()));
                if (oneOff) app.choose(id, name, saveToMenu.isChecked() ? course : -1);
                else app.editActivity(id, name, course);
            }
            setResult(RESULT_OK);
            finish();
        } catch (IllegalArgumentException e) {
            input.setError(e.getMessage());
            input.requestFocus();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("file", file);
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        try {
            // Copy a bounded, orientation-correct version. No dependency on URI grants
            // or network access when an alarm goes off.
            ImageDecoder.Source source =
                    ImageDecoder.createSource(getContentResolver(), data.getData());
            Bitmap bitmap =
                    ImageDecoder.decodeBitmap(
                            source,
                            (decoder, info, src) -> {
                                int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                                float scale = Math.min(1f, 960f / Math.max(w, h));
                                decoder.setTargetSize(
                                        Math.max(1, Math.round(w * scale)),
                                        Math.max(1, Math.round(h * scale)));
                                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                            });
            String name = UUID.randomUUID() + ".jpg";
            try (OutputStream out = new FileOutputStream(new File(getCacheDir(), name))) {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)) throw new IOException();
            }
            file = name;
            preview.setImageBitmap(bitmap);
            preview.setVisibility(View.VISIBLE);
            removePhoto.setVisibility(View.VISIBLE);
        } catch (IOException | RuntimeException error) {
            Toast.makeText(this, "Couldn’t load that photo. Try another image.", Toast.LENGTH_LONG)
                    .show();
        }
    }
}
