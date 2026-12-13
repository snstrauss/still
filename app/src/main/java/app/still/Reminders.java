package app.still;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

public class Reminders {
    private final Path settings;
    private final History history;
    private final Prompts prompts;
    private final Clock clock;
    private final Delivery delivery;

    public Reminders(Path files, Clock clock, Delivery delivery) {
        settings = files.resolve("settings.properties");
        history = new History(files);
        prompts = new Prompts(files);
        this.clock = clock;
        this.delivery = delivery;
    }

    public Reminder open(UUID id) {
        Post post = history.open(id, clock.instant());
        return post == null ? null : new Reminder(post, clock, history, delivery);
    }

    public boolean enabled() {
        return Boolean.parseBoolean(LocalData.read(settings).getProperty("enabled"));
    }

    public String prompt() {
        return prompts.all().get(0).text();
    }

    public void setEnabled(boolean enabled) {
        var data = LocalData.read(settings);
        data.setProperty("enabled", String.valueOf(enabled));
        if (enabled) {
            Instant time = clock.instant().plusSeconds(60);
            delivery.schedule(time);
            data.setProperty("alarm", time.toString());
        } else {
            delivery.cancelAlarm();
            data.remove("alarm");
        }
        LocalData.write(settings, data);
    }

    public void onAlarm() {
        var data = LocalData.read(settings);
        String alarm = data.getProperty("alarm");
        if (alarm == null || clock.instant().isBefore(Instant.parse(alarm))) return;
        data.remove("alarm");
        LocalData.write(settings, data);
        var available = prompts.all();
        int index = prompts.nextIndex(available.size());
        Prompt prompt = available.get(index);
        Post post = new Post(UUID.randomUUID(), clock.instant(), prompt.text(), prompt.image());
        if (delivery.post(post, Duration.ofMinutes(5))) {
            history.record(post);
            prompts.posted(index);
        }
    }
}
