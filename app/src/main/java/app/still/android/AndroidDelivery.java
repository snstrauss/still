package app.still.android;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.ThumbnailUtils;

import app.still.Delivery;
import app.still.Post;
import app.still.R;
import app.still.Reminders;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

final class AndroidDelivery implements Delivery {
    static final String CHANNEL = "reminders";
    private static final int NOTIFICATION = 1;

    private final Context context;
    private final NotificationManager notifications;
    private final AlarmManager alarms;

    AndroidDelivery(Context context) {
        this.context = context;
        notifications = context.getSystemService(NotificationManager.class);
        alarms = context.getSystemService(AlarmManager.class);
        notifications.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH));
    }

    Reminders reminders() {
        return new Reminders(context.getFilesDir().toPath(), Clock.systemDefaultZone(), this);
    }

    boolean notificationsAllowed() {
        return notifications.areNotificationsEnabled()
                && notifications.getNotificationChannel(CHANNEL).getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    boolean alarmsAllowed() {
        return alarms.canScheduleExactAlarms();
    }

    private PendingIntent alarm() {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, AlarmReceiver.class),
                PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void schedule(Instant time) {
        if (!alarmsAllowed()) return;
        try {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.toEpochMilli(), alarm());
        } catch (SecurityException revoked) {
            if (alarmsAllowed()) throw revoked;
            // Keep the plan. Android broadcasts when exact alarm access returns.
        }
    }

    @Override public void cancelAlarm() {
        alarms.cancel(alarm());
    }

    private PendingIntent open(UUID id) {
        Intent intent = new Intent(context, ReminderActivity.class)
                .setAction(id.toString())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void clear(UUID id) {
        // A newer post may already be using the same notification slot.
        for (var active : notifications.getActiveNotifications()) {
            if (active.getId() == NOTIFICATION && open(id).equals(active.getNotification().contentIntent)) {
                notifications.cancel(NOTIFICATION);
            }
        }
    }

    @Override public boolean post(Post reminder, Duration timeout) {
        if (!notificationsAllowed()) return false;
        var builder = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.sun)
                .setColor(context.getColor(R.color.pine))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentTitle(reminder.prompt())
                .setContentIntent(open(reminder.id()))
                .setTimeoutAfter(timeout.toMillis());
        Bitmap image = PromptImages.load(context, reminder.image());
        if (image != null) {
            builder.setLargeIcon(ThumbnailUtils.extractThumbnail(image, 160, 160))
                    .setStyle(new Notification.BigPictureStyle()
                            .bigPicture(PromptImages.expanded(image))
                            .bigLargeIcon((Bitmap) null));
        }
        notifications.notify(NOTIFICATION, builder.build());
        return true;
    }
}
