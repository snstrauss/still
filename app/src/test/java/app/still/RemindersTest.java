package app.still;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.UUID;

public class RemindersTest {
    static class Phone implements Delivery {
        Instant alarm;
        Post visible;
        Duration timeout;
        public boolean post(Post reminder, Duration timeout) {
            this.visible = reminder;
            this.timeout = timeout;
            return true;
        }

        public void clear(UUID id) {
            if (visible != null && visible.id().equals(id)) visible = null;
        }

        public void schedule(Instant time) { alarm = time; }
        public void cancelAlarm() { alarm = null; }
    }

    public static void main(String[] args) {
        Path files = Path.of(args[0]);
        Clock now = Clock.fixed(Instant.parse("2026-08-10T10:00:00Z"), ZoneOffset.UTC);
        Phone phone = new Phone();
        Reminders reminders = new Reminders(files, now, phone);
        assert !reminders.enabled();
        assert reminders.prompt().equals("Do I still want to be doing this?");

        reminders.setEnabled(true);
        assert phone.alarm.isAfter(now.instant());
        assert new Reminders(files, now, phone).enabled();
        reminders.setEnabled(false);
        assert phone.alarm == null;
        reminders.setEnabled(true);

        // The process can be recreated by Android on alarm delivery.
        Instant due = phone.alarm;
        new Reminders(files, Clock.fixed(due, ZoneOffset.UTC), phone).onAlarm();
        assert phone.visible.prompt().equals("Do I still want to be doing this?");
        assert phone.timeout.equals(Duration.ofMinutes(5));
        var posts = new History(files).posts();
        assert posts.size() == 1;
        assert posts.get(0).postedAt().equals(due);
        assert posts.get(0).equals(phone.visible);

        new Reminders(files, Clock.fixed(due, ZoneOffset.UTC), phone).onAlarm();
        assert new History(files).posts().size() == 1 : "one post per alarm";
    }
}
