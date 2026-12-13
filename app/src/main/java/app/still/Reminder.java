package app.still;

import java.time.Clock;
import java.util.List;

public final class Reminder {
    private final Post post;
    private final Clock clock;
    private final History history;
    private final Delivery delivery;
    private final Menu menu;
    private final long choicesAt;

    Reminder(Post post, Clock clock, History history, Delivery delivery, Menu menu) {
        this.post = post;
        this.clock = clock;
        this.history = history;
        this.delivery = delivery;
        this.menu = menu;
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
        var suggestions = choice == Response.CHANGE ? menu.suggest() : List.<Menu.Item>of();
        if (!history.answer(post.id(), choice, clock.instant(), suggestions)) return false;
        delivery.clear(Delivery.REMINDER_SLOT, post.id());
        return true;
    }
}
