package dev.still;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;

import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

import java.io.*;
import java.time.Duration;
import java.util.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w412dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AndroidFlowTest {
    @Test
    public void scheduleAndLibrarySurviveRestart() throws Exception {
        MainActivity home = Robolectric.buildActivity(MainActivity.class).setup().get();
        render(home, "home");
        find(home.body, "One more reminder").performClick();
        assertEquals(4, home.app.count());
        home.app.editPrompt(null, "Time for a break?", "");
        LocalStore store = new LocalStore(home);
        Still restarted = new Still(store, home.phone, new Random());
        assertEquals(4, restarted.count());
        assertEquals(2, restarted.prompts().size());
        store.close();
    }

    private View find(View v, String label) {
        if (label.equals(v.getContentDescription())
                || (v instanceof TextView t && label.equals(t.getText().toString()))) return v;
        if (v instanceof ViewGroup g) {
            for (int i = 0; i < g.getChildCount(); i++) {
                View match = find(g.getChildAt(i), label);
                if (match != null) return match;
            }
        }
        return null;
    }

    private void render(Screen screen, String name) throws IOException {
        String dir = System.getProperty("render.dir");
        if (dir == null) return;
        View root = screen.getWindow().getDecorView();
        shadowOf(Looper.getMainLooper()).idle();
        Bitmap frame =
                Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(frame));
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            frame.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    @Test
    public void postedNotificationOpensDelayedChoiceAndPersistsChange() throws Exception {
        StillApp phone = (StillApp) RuntimeEnvironment.getApplication();
        shadowOf(phone).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        shadowOf(phone.notifications).setNotificationsEnabled(true);
        class Device implements Still.Device {
            long time = java.time.Instant.parse("2026-05-01T08:00:00Z").toEpochMilli();
            long scheduled;

            public long now() {
                return time;
            }

            public java.time.ZoneId zone() {
                return java.time.ZoneOffset.UTC;
            }

            public void schedule(long when) {
                scheduled = when;
                phone.schedule(when);
            }

            public boolean post(JSONObject e, long timeout) {
                return phone.post(e, timeout);
            }

            public void clear() {
                phone.clear();
            }
        }
        Device clock = new Device();
        LocalStore store = new LocalStore(phone);
        phone.model = new Still(store, clock, new Random(1));
        phone.model.enable(true);
        clock.time = clock.scheduled;
        phone.model.receive(clock.scheduled);
        Notification n = shadowOf(phone.notifications).getNotification(StillApp.POST);
        assertNotNull(n);
        assertEquals(300000, n.getTimeoutAfter());
        assertEquals(
                "Do I still want to be doing this?", n.extras.getString(Notification.EXTRA_TITLE));
        Intent intent = shadowOf(n.contentIntent).getSavedIntent();
        PauseActivity pause = Robolectric.buildActivity(PauseActivity.class, intent).setup().get();
        View change = find(pause.body, "Do something else");
        assertFalse(change.isShown());
        assertFalse(find(pause.body, "Keep doing this").isShown());
        clock.time += 3500;
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(3500));
        assertTrue(change.isShown());
        render(pause, "pause");
        change.performClick();
        render(pause, "suggestions");
        assertNull(shadowOf(phone.notifications).getNotification(StillApp.POST));
        assertEquals("change", store.history(0, 1).get(0).optString("response"));
        pause.finish();
        store.close();
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-night-xhdpi")
    public void smallNightScreenAndMenu() throws Exception {
        MainActivity home = Robolectric.buildActivity(MainActivity.class).setup().get();
        render(home, "night");
        Intent menu = new Intent(home, LibraryActivity.class).putExtra("type", "menu");
        LibraryActivity library =
                Robolectric.buildActivity(LibraryActivity.class, menu).setup().get();
        render(library, "menu");
        find(library.body, "Add activity").performClick();
        Intent editor = shadowOf(library).getNextStartedActivity();
        EditorActivity edit = Robolectric.buildActivity(EditorActivity.class, editor).setup().get();
        ((EditText) edit.findViewById(R.id.entry)).setText("Make tea");
        find(edit.body, "Dessert").performClick();
        find(edit.body, "Save").performClick();
        assertTrue(
                home.app.menu().stream()
                        .anyMatch(
                                e ->
                                        e.optString("text").equals("Make tea")
                                                && e.optInt("course") == 2));
    }

    @Test
    public void picturePostReplacesThePreviousNotificationAndCanBeCleared() throws Exception {
        StillApp phone = (StillApp) RuntimeEnvironment.getApplication();
        shadowOf(phone).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        shadowOf(phone.notifications).setNotificationsEnabled(true);
        JSONObject event = Data.object("id", "1", "text", "Pause?");
        assertTrue(phone.post(event, Still.EXPIRY));
        try (OutputStream stream = phone.openFileOutput("photo.jpg", 0)) {
            Bitmap image = Bitmap.createBitmap(240, 480, Bitmap.Config.ARGB_8888);
            image.eraseColor(Color.BLUE);
            image.compress(Bitmap.CompressFormat.JPEG, 90, stream);
        }
        Data.update(event, "id", "2", "text", "Look up?", "image", "photo.jpg");
        assertTrue(phone.post(event, Still.EXPIRY));
        assertEquals(1, phone.notifications.getActiveNotifications().length);
        Notification posted = shadowOf(phone.notifications).getNotification(StillApp.POST);
        assertNotNull(posted.getLargeIcon());
        assertEquals("Look up?", posted.extras.getString(Notification.EXTRA_TITLE));
        assertTrue(
                posted.extras.containsKey(Notification.EXTRA_PICTURE)
                        || posted.extras.containsKey(Notification.EXTRA_PICTURE_ICON));
        phone.clear();
        assertEquals(0, phone.notifications.getActiveNotifications().length);
    }
}
