package app.still;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class Phone implements Delivery {
    static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-08-10T08:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        public Instant instant() { return now; }
    }

    final TestClock clock = new TestClock();

    Reminders start(Path files) {
        var app = new Reminders(files, clock, this);
        app.setEnabled(true);
        return app;
    }

    Post deliver(Path files) {
        elapse(Duration.between(clock.now, alarm));
        clock.now = alarm;
        new Reminders(files, clock, this).onAlarm();
        assert visible().postedAt().equals(clock.now);
        return visible();
    }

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
