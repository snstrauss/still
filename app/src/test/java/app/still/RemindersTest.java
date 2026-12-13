package app.still;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;

public class RemindersTest {
    static class Phone implements Delivery {
        Instant alarm;
        private record Notification(Post post, Duration expires) {}
        private final Map<Integer, Notification> active = new HashMap<>();
        private Duration elapsed = Duration.ZERO;

        public boolean post(int slot, Post reminder, Duration timeout) {
            active.put(slot, new Notification(reminder, elapsed.plus(timeout)));
            return true;
        }

        void elapse(Duration duration) {
            elapsed = elapsed.plus(duration);
            active.values().removeIf(entry -> elapsed.compareTo(entry.expires()) >= 0);
        }

        Post visible() {
            assert active.size() <= 1 : "stacked notifications";
            return active.isEmpty() ? null : active.values().iterator().next().post();
        }

        public void clear(int slot, UUID id) {
            active.computeIfPresent(slot, (key, entry) -> entry.post().id().equals(id) ? null : entry);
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
        assert phone.visible().prompt().equals("Do I still want to be doing this?");
        var posts = new History(files).posts();
        assert posts.size() == 1;
        assert posts.get(0).postedAt().equals(due);
        assert posts.get(0).equals(phone.visible());

        new Reminders(files, Clock.fixed(due, ZoneOffset.UTC), phone).onAlarm();
        assert new History(files).posts().size() == 1 : "one post per alarm";

        // Android's timeout uses elapsed time. Move the wall clock to the next
        // alarm while the first post is still active to exercise replacement.
        phone.elapse(Duration.ofMinutes(4));
        new Reminders(files, Clock.fixed(phone.alarm, ZoneOffset.UTC), phone).onAlarm();
        var newer = phone.visible();
        assert newer != null && !newer.id().equals(posts.get(0).id());
        phone.elapse(Duration.ofMillis(299999));
        assert newer.equals(phone.visible());
        phone.elapse(Duration.ofMillis(1));
        assert phone.visible() == null;
    }
}
