package dev.still;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;

import org.json.JSONObject;

import java.io.File;
import java.time.ZoneId;
import java.util.Random;

public final class StillApp extends Application implements Still.Device {
    static final String CHANNEL = "reminders";
    static final int POST = 1;
    Still model;
    LocalStore store;
    AlarmManager alarms;
    NotificationManager notifications;

    @Override
    public void onCreate() {
        super.onCreate();
        alarms = getSystemService(AlarmManager.class);
        notifications = getSystemService(NotificationManager.class);
        NotificationChannel channel =
                new NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH);
        channel.enableVibration(true);
        notifications.createNotificationChannel(channel);
        store = new LocalStore(this);
        model = new Still(store, this, new Random());
    }

    @Override
    public void onTerminate() {
        store.close();
        super.onTerminate();
    }

    boolean allowed() {
        return notifications.areNotificationsEnabled()
                && notifications.getNotificationChannel(CHANNEL).getImportance()
                        != NotificationManager.IMPORTANCE_NONE;
    }

    public long now() {
        return System.currentTimeMillis();
    }

    public ZoneId zone() {
        return ZoneId.systemDefault();
    }

    private PendingIntent tick(int code, long when) {
        Intent intent =
                new Intent(this, Alarm.class).setAction("dev.still.POST").putExtra("when", when);
        return PendingIntent.getBroadcast(
                this,
                code,
                intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_CANCEL_CURRENT);
    }

    public void schedule(long when) {
        PendingIntent exact = tick(0, when);
        PendingIntent fallback = tick(1, when);
        if (when == 0) {
            alarms.cancel(exact);
            alarms.cancel(fallback);
            return;
        }
        // Revoking special access kills the process and removes exact alarms.
        // Leave a redundant inexact alarm. The next schedule cancels both tokens.
        boolean precise = false;
        if (alarms.canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, exact);
                precise = true;
            } catch (SecurityException revoked) {
                // Access changed between checking and registering.
            }
        }
        alarms.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, when + (precise ? Still.MINUTE : 0), fallback);
    }

    Bitmap photo(String file) {
        if (file.isEmpty()) return null;
        File local = new File(getFilesDir(), file);
        if (!local.exists()) local = new File(getCacheDir(), file);
        return BitmapFactory.decodeFile(local.getPath());
    }

    // BigPictureStyle uses a wide center-cropped viewport. Preserve portrait edges
    // inside a landscape canvas instead of letting the system crop the subject.
    private Bitmap expanded(Bitmap image) {
        Bitmap frame = Bitmap.createBitmap(900, 450, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(frame);
        canvas.drawColor(0xff173d35);
        Matrix fit = new Matrix();
        fit.setRectToRect(
                new RectF(0, 0, image.getWidth(), image.getHeight()),
                new RectF(0, 0, 900, 450),
                Matrix.ScaleToFit.CENTER);
        canvas.drawBitmap(image, fit, new Paint(Paint.FILTER_BITMAP_FLAG));
        return frame;
    }

    public boolean post(JSONObject event, long timeout) {
        if (!allowed()) return false;
        Intent intent =
                new Intent(this, PauseActivity.class)
                        .setData(Uri.parse("still:/" + event.optString("id")))
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent tap =
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        String prompt = event.optString("text");
        Notification.Builder builder =
                new Notification.Builder(this, CHANNEL)
                        .setSmallIcon(R.drawable.mark)
                        .setColor(0xff246251)
                        .setContentTitle(prompt)
                        .setStyle(
                                new Notification.BigTextStyle()
                                        .bigText(prompt)
                                        .setBigContentTitle("still"))
                        .setCategory(Notification.CATEGORY_REMINDER)
                        .setContentIntent(tap)
                        .setAutoCancel(true)
                        .setTimeoutAfter(timeout);
        Bitmap image = photo(event.optString("image"));
        if (image != null) {
            builder.setLargeIcon(
                    Bitmap.createScaledBitmap(
                            image,
                            Math.max(
                                    1,
                                    image.getWidth()
                                            * 160
                                            / Math.max(image.getWidth(), image.getHeight())),
                            Math.max(
                                    1,
                                    image.getHeight()
                                            * 160
                                            / Math.max(image.getWidth(), image.getHeight())),
                            true));
            builder.setStyle(
                    new Notification.BigPictureStyle()
                            .bigPicture(expanded(image))
                            .bigLargeIcon((Bitmap) null)
                            .setBigContentTitle(prompt));
        }
        try {
            notifications.notify(POST, builder.build());
            return true;
        } catch (SecurityException revoked) {
            return false;
        }
    }

    public void clear() {
        notifications.cancel(POST);
    }

    public static final class Alarm extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            Still app = ((StillApp) context.getApplicationContext()).model;
            switch (intent.getAction()) {
                case "dev.still.POST" -> app.receive(intent.getLongExtra("when", 0));
                case Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> app.replan();
                default -> app.restore();
            }
        }
    }
}
