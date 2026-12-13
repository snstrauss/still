package app.still;

import java.time.Clock;

public final class Reminder {
    private final Post post;
    private final Clock clock;
    private final History history;
    private final Delivery delivery;
    private final long choicesAt;

    Reminder(Post post, Clock clock, History history, Delivery delivery) {
        this.post = post;
        this.clock = clock;
        this.history = history;
        this.delivery = delivery;
        choicesAt = clock.millis() + 3000;
    }

    public Post post() {
        return post;
    }

    public long pauseMillis() {
        return Math.max(0, choicesAt - clock.millis());
    }

    public boolean respond(Response choice) {
        if (pauseMillis() > 0) return false;
        if (!history.answer(post.id(), choice, clock.instant())) return false;
        delivery.clear(post.id());
        return true;
    }
}
