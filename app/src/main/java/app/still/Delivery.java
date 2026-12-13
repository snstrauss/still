package app.still;

import java.time.Instant;
import java.time.Duration;

public interface Delivery {
    void schedule(Instant time);
    void cancelAlarm();
    boolean post(Post reminder, Duration timeout);
}
