package app.still;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Properties;
import java.util.stream.Collectors;

record AlarmPlan(ZoneId zone, Instant plannedAt, Deque<Instant> upcoming) {
    static AlarmPlan read(Properties data) {
        if (!data.containsKey("alarms")) return null;
        var times = new ArrayDeque<Instant>();
        for (String time : data.getProperty("alarms").split(",")) times.add(Instant.parse(time));
        return new AlarmPlan(ZoneId.of(data.getProperty("zone")),
                Instant.parse(data.getProperty("plannedAt")), times);
    }

    void write(Properties data) {
        data.setProperty("zone", zone.getId());
        data.setProperty("plannedAt", plannedAt.toString());
        data.setProperty("alarms", upcoming.stream().map(Instant::toString).collect(Collectors.joining(",")));
    }

    static void clear(Properties data) {
        data.remove("zone");
        data.remove("plannedAt");
        data.remove("alarms");
    }

    boolean validAt(Clock clock) {
        return zone.equals(clock.getZone()) && !clock.instant().isBefore(plannedAt)
                && !upcoming.getFirst().atZone(zone).toLocalDate().isBefore(LocalDate.now(clock));
    }
}
