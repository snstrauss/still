package app.still;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Properties;

public record Schedule(LocalTime earliest, LocalTime latest, int count) {
    static final Schedule DEFAULT = new Schedule(LocalTime.of(9, 0), LocalTime.of(21, 0), 3);

    public Schedule {
        if (!earliest.isBefore(latest)) throw new IllegalArgumentException("Choose a later end time.");
        if (count < 1) throw new IllegalArgumentException("Enter a daily count of at least 1.");
    }

    static Schedule read(Properties data) {
        if (!data.containsKey("earliest")) return DEFAULT;
        return new Schedule(LocalTime.parse(data.getProperty("earliest")),
                LocalTime.parse(data.getProperty("latest")), Integer.parseInt(data.getProperty("count")));
    }

    void write(Properties data) {
        data.setProperty("earliest", earliest.toString());
        data.setProperty("latest", latest.toString());
        data.setProperty("count", Integer.toString(count));
    }

    static final Duration MIN_SPACING = Duration.ofMinutes(15);
    static final Duration MAX_LATENESS = Duration.ofMinutes(1);
    private static final long GAP = MIN_SPACING.plus(MAX_LATENESS).toSeconds();
    private static final long JITTER_SECONDS = 15;

    // A wall time skipped by daylight saving ends the old interval and starts the new one.
    private static long boundary(LocalDateTime local, ZoneId zone, boolean start) {
        var transition = zone.getRules().getTransition(local);
        if (transition != null && transition.isGap()) {
            return transition.toEpochSecond() - (start ? 0 : 1);
        }
        return local.atZone(zone).toEpochSecond();
    }

    List<Instant> times(LocalDate day, ZoneId zone, Instant after, int remaining) {
        long first = Math.max(boundary(day.atTime(earliest), zone, true), after.getEpochSecond() + 1);
        long last = boundary(day.atTime(latest), zone, false);
        if (first >= last || remaining <= 0) return List.of();
        // Keep the final alarm inside the window even when delivered late.
        // For a very short window, split the time between variation and latency.
        last -= Math.min(MAX_LATENESS.toSeconds(), (last - first + 1) / 2);
        int capacity = (int) ((last - first + GAP) / (GAP + JITTER_SECONDS));
        int size = Math.min(remaining, Math.max(1, capacity));
        // Reserve the gaps, then divide the spare time into equal sections.
        // Pick one independently jittered moment from each section.
        long spare = last - first - (size - 1) * GAP;
        var times = new ArrayList<Instant>();
        for (int i = 0; i < size; i++) {
            long offset = ThreadLocalRandom.current().nextLong(i * spare / size, (i + 1) * spare / size + 1);
            times.add(Instant.ofEpochSecond(first + i * GAP + offset));
        }
        return times;
    }
}
