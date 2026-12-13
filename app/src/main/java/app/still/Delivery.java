package app.still;

import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

public interface Delivery {
    void schedule(Instant time);
    void cancelAlarm();
    void clear(UUID id);
    boolean post(Post reminder, Duration timeout);
}
