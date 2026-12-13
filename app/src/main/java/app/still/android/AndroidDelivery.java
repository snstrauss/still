package app.still.android;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import app.still.Delivery;
import app.still.Post;
import app.still.R;
import app.still.Reminders;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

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
        alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.toEpochMilli(), alarm());
    }

    @Override public void cancelAlarm() {
        alarms.cancel(alarm());
    }

    @Override public boolean post(Post reminder, Duration timeout) {
        if (!notificationsAllowed()) return false;
        Notification notification = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.sun)
                .setColor(context.getColor(R.color.pine))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentTitle(reminder.prompt())
                .setTimeoutAfter(timeout.toMillis())
                .build();
        notifications.notify(NOTIFICATION, notification);
        return true;
    }
}
