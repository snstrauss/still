package app.still;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Properties;
import java.util.stream.Collectors;
import java.util.UUID;

public class Reminders {
    private static final Duration MIN_SPACING = Duration.ofMinutes(15);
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
        return post == null ? null : new Reminder(post, clock, history, delivery, new Menu(settings.getParent()));
    }

    public boolean enabled() {
        return Boolean.parseBoolean(LocalData.read(settings).getProperty("enabled"));
    }

    public Schedule schedule() {
        return Schedule.read(LocalData.read(settings));
    }

    public void saveSchedule(Schedule schedule) {
        var data = LocalData.read(settings);
        schedule.write(data);
        reschedule(data);
    }

    public String prompt() {
        return prompts.all().get(0).text();
    }

    public void setEnabled(boolean enabled) {
        var data = LocalData.read(settings);
        data.setProperty("enabled", String.valueOf(enabled));
        reschedule(data);
    }

    private void reschedule(Properties data) {
        if (!Boolean.parseBoolean(data.getProperty("enabled"))) {
            delivery.cancelAlarm();
            data.remove("alarms");
            LocalData.write(settings, data);
            return;
        }
        Schedule schedule = Schedule.read(data);
        var today = LocalDate.now(clock);
        Instant after = clock.instant();
        int remaining = schedule.count();
        for (Post post : history.posts()) {
            LocalDate posted = post.postedAt().atZone(clock.getZone()).toLocalDate();
            if (posted.isAfter(today)) continue;
            if (posted.equals(today)) remaining--;
            var limit = post.postedAt().plus(MIN_SPACING);
            if (after.isBefore(limit)) after = limit;
        }
        var times = schedule.times(today, clock.getZone(), after, remaining);
        scheduleNext(data, new ArrayDeque<>(times), after);
    }

    private void scheduleNext(Properties data, Deque<Instant> times, Instant after) {
        Schedule schedule = Schedule.read(data);
        LocalDate day = LocalDate.now(clock);
        while (times.isEmpty()) {
            day = day.plusDays(1);
            times.addAll(schedule.times(day, clock.getZone(), after, schedule.count()));
        }
        data.setProperty("zone", clock.getZone().getId());
        data.setProperty("plannedAt", clock.instant().toString());
        data.setProperty("alarms", times.stream().map(Instant::toString).collect(Collectors.joining(",")));
        LocalData.write(settings, data);
        delivery.schedule(times.getFirst());
    }

    public void recover() {
        advance(false);
    }

    public void onAlarm() {
        advance(true);
    }

    private void advance(boolean fromAlarm) {
        var data = LocalData.read(settings);
        if (!Boolean.parseBoolean(data.getProperty("enabled"))) return;
        if (!data.containsKey("alarms") || !clock.getZone().getId().equals(data.getProperty("zone"))) {
            reschedule(data);
            return;
        }

        Instant now = clock.instant();
        var times = new ArrayDeque<Instant>();
        for (String time : data.getProperty("alarms").split(",")) times.add(Instant.parse(time));
        Instant due = times.getFirst();
        if (now.isBefore(Instant.parse(data.getProperty("plannedAt")))
                || due.atZone(clock.getZone()).toLocalDate().isBefore(LocalDate.now(clock))) {
            reschedule(data);
            return;
        }
        while (!times.isEmpty() && !times.getFirst().isAfter(now)) times.removeFirst();
        boolean onTime = fromAlarm && !now.isBefore(due) && !now.isAfter(due.plusSeconds(60));
        scheduleNext(data, times, onTime ? now.plus(MIN_SPACING) : now);
        if (!onTime) return;
        var schedule = Schedule.read(data);
        var local = now.atZone(clock.getZone()).toLocalTime();
        if (local.isBefore(schedule.earliest()) || local.isAfter(schedule.latest())) return;
        var available = prompts.all();
        int index = prompts.nextIndex(available.size());
        Prompt prompt = available.get(index);
        Post post = new Post(UUID.randomUUID(), now, prompt.text(), prompt.image());
        if (delivery.post(post, Duration.ofMinutes(5))) {
            history.record(post, schedule);
            prompts.posted(index);
        }
    }
}
