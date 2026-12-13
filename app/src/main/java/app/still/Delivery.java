package app.still;

import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

public interface Delivery {
    int REMINDER_SLOT = 1;
    Duration EXPIRY = Duration.ofMinutes(5);

    void schedule(Instant time);
    void cancelAlarm();
    void clear(int slot, UUID id);
    boolean post(int slot, Post reminder, Duration timeout);
}
