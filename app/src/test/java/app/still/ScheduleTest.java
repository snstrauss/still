package app.still;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;

public class ScheduleTest {
    private final Path files;
    private final RemindersTest.Phone phone = new RemindersTest.Phone();

    private ScheduleTest(Path files) {
        this.files = files;
    }

    private Reminders at(Instant now) {
        return new Reminders(files, Clock.fixed(now, ZoneOffset.ofHours(2)), phone);
    }

    public static void main(String[] args) {
        Path root = Path.of(args[0]);
        new ScheduleTest(root.resolve("defaults")).defaults();
        new ScheduleTest(root.resolve("editWhileOff")).editWhileOff();
        new ScheduleTest(root.resolve("dailySpread")).dailySpread();
        new ScheduleTest(root.resolve("invalidEdits")).invalidEdits();
        new ScheduleTest(root.resolve("editAndResume")).editAndResume();
        new ScheduleTest(root.resolve("snapshot")).snapshot();
        new ScheduleTest(root.resolve("lateDelivery")).lateDelivery();
        new ScheduleTest(root.resolve("reboot")).reboot();
        new ScheduleTest(root.resolve("zoneChange")).zoneChange();
        new ScheduleTest(root.resolve("tightWindow")).tightWindow();
        new ScheduleTest(root.resolve("windowEnd")).windowEnd();
        new ScheduleTest(root.resolve("missingHour")).missingHour();
        new ScheduleTest(root.resolve("clockCorrection")).clockCorrection();
        new ScheduleTest(root.resolve("spacingAtMidnight")).spacingAtMidnight();
    }

    private void defaults() {
        var app = at(Instant.parse("2026-08-10T06:00:00Z"));
        var schedule = app.schedule();
        assert schedule.earliest().equals(LocalTime.of(9, 0));
        assert schedule.latest().equals(LocalTime.of(21, 0));
        assert schedule.count() == 3;
        assert !app.enabled();
        assert phone.alarm == null;
    }

    private void editWhileOff() {
        var now = Instant.parse("2026-08-10T06:00:00Z");
        Schedule custom = new Schedule(LocalTime.of(10, 15), LocalTime.of(13, 45), 2);
        at(now).saveSchedule(custom);
        assert at(now).schedule().equals(custom);
        assert !at(now).enabled();
        assert phone.alarm == null;
    }

    private void dailySpread() {
        Instant start = Instant.parse("2026-08-10T07:00:00Z"); // 9 a.m. local
        at(start.minusSeconds(3600)).setEnabled(true);
        var firstTimes = new java.util.HashSet<Duration>();
        for (int day = 0; day < 5; day++) {
            Instant first = phone.alarm;
            firstTimes.add(Duration.between(start, first));
            for (int n = 0; n < 3; n++) {
                Instant due = phone.alarm;
                assert !due.isBefore(start) && !due.isAfter(start.plus(Duration.ofHours(12)));
                at(due).onAlarm();
                assert phone.visible().postedAt().equals(due);
                assert Duration.between(due, phone.alarm).toMinutes() >= 15;
            }
            assert Duration.between(first, phone.visible().postedAt()).toHours() >= 4;
            start = start.plus(Duration.ofDays(1));
        }
        assert firstTimes.size() > 1;
        assert new History(files).posts().size() == 15;
    }

    private void invalidEdits() {
        var app = at(Instant.parse("2026-08-10T06:00:00Z"));
        var original = app.schedule();
        for (int[] fields : new int[][] {{21, 9, 3}, {9, 9, 1}, {9, 21, 0}}) {
            try {
                app.saveSchedule(new Schedule(LocalTime.of(fields[0], 0), LocalTime.of(fields[1], 0), fields[2]));
                throw new AssertionError("Invalid schedule accepted");
            } catch (IllegalArgumentException expected) {
                assert app.schedule().equals(original);
            }
        }
    }

    private void editAndResume() {
        var morning = Instant.parse("2026-08-10T06:00:00Z");
        var app = at(morning);
        app.saveSchedule(new Schedule(LocalTime.of(8, 0), LocalTime.of(8, 3), 1));
        app.setEnabled(true);
        var first = phone.alarm;
        at(first).onAlarm();
        Schedule revised = new Schedule(LocalTime.of(8, 0), LocalTime.of(8, 25), 2);
        at(first).saveSchedule(revised);
        assert !phone.alarm.isAfter(morning.plusSeconds(25 * 60));
        assert Duration.between(first, phone.alarm).toMinutes() >= 15;

        at(first).setEnabled(false);
        assert phone.alarm == null;
        assert at(first).schedule().equals(revised);
        var resume = morning.plusSeconds(22 * 60);
        at(resume).setEnabled(true);
        var second = phone.alarm;
        assert second.isAfter(resume) && !second.isAfter(morning.plusSeconds(25 * 60));
        at(second).onAlarm();
        assert !phone.alarm.isBefore(morning.plus(Duration.ofDays(1)));

        at(second).saveSchedule(new Schedule(LocalTime.of(9, 0), LocalTime.of(20, 0), 1));
        assert !phone.alarm.isBefore(Instant.parse("2026-08-11T07:00:00Z"));
        assert new History(files).posts().size() == 2;
    }

    private void snapshot() {
        var app = at(Instant.parse("2026-08-10T06:00:00Z"));
        var initial = app.schedule();
        app.setEnabled(true);
        var first = phone.alarm;
        at(first).onAlarm();
        Post shown = phone.visible();
        var changed = new Schedule(LocalTime.of(15, 0), LocalTime.of(17, 0), 2);
        at(first).saveSchedule(changed);
        at(phone.alarm).onAlarm();
        History history = new History(files);
        assert !phone.visible().equals(shown);
        assert history.schedule(shown.id()).equals(initial);
        assert history.schedule(phone.visible().id()).equals(changed);
    }

    private void lateDelivery() {
        var now = Instant.parse("2026-08-10T06:00:00Z");
        at(now).setEnabled(true);
        var late = phone.alarm.plus(Duration.ofMinutes(10));
        at(late).onAlarm();
        assert phone.visible() == null;
        int delivered = 0;
        while (phone.alarm.isBefore(Instant.parse("2026-08-10T22:00:00Z"))) {
            assert phone.alarm.isAfter(late);
            at(phone.alarm).onAlarm();
            delivered++;
        }
        assert delivered == 2;
        assert new History(files).posts().size() == 2;
    }

    private void reboot() {
        var morning = Instant.parse("2026-08-10T06:00:00Z");
        at(morning).setEnabled(true);
        var planned = phone.alarm;
        phone.alarm = null;
        at(morning).recover();
        assert planned.equals(phone.alarm);
        phone.alarm = null;
        at(planned.plusSeconds(1)).recover();
        assert phone.alarm.isAfter(planned);
        assert phone.visible() == null;
        assert new History(files).posts().isEmpty();

        phone.alarm = null;
        at(morning.plus(Duration.ofDays(3))).recover();
        assert !phone.alarm.isBefore(Instant.parse("2026-08-13T07:00:00Z"));
        assert !phone.alarm.isAfter(Instant.parse("2026-08-13T19:00:00Z"));
        assert phone.visible() == null;
    }

    private void zoneChange() {
        var morning = Instant.parse("2026-08-10T06:00:00Z");
        var app = at(morning);
        app.saveSchedule(new Schedule(LocalTime.of(9, 0), LocalTime.of(9, 1), 5));
        app.setEnabled(true);
        var moved = new Reminders(files, Clock.fixed(morning, ZoneOffset.UTC), phone);
        moved.recover();
        assert !phone.alarm.isBefore(Instant.parse("2026-08-10T09:00:00Z"));
        assert !phone.alarm.isAfter(Instant.parse("2026-08-10T09:01:00Z"));
        new Reminders(files, Clock.fixed(phone.alarm, ZoneOffset.UTC), phone).onAlarm();
        assert !phone.alarm.isBefore(Instant.parse("2026-08-11T09:00:00Z"));
    }

    private void tightWindow() {
        var start = Instant.parse("2026-08-10T07:00:00Z");
        var app = at(start.minusSeconds(60));
        app.saveSchedule(new Schedule(LocalTime.of(9, 0), LocalTime.of(9, 32), 3));
        app.setEnabled(true);
        var firstTimes = new java.util.HashSet<Duration>();
        for (int day = 0; day < 5; day++) {
            firstTimes.add(Duration.between(start, phone.alarm));
            var first = phone.alarm.plusSeconds(60);
            at(first).onAlarm();
            assert phone.visible().postedAt().equals(first);
            assert Duration.between(first, phone.alarm).toMinutes() >= 15;
            var second = phone.alarm.plusSeconds(60);
            assert !second.isAfter(start.plusSeconds(32 * 60));
            at(second).onAlarm();
            assert phone.visible().postedAt().equals(second);
            start = start.plus(Duration.ofDays(1));
            assert !phone.alarm.isBefore(start);
        }
        assert firstTimes.size() > 1;
    }

    private void windowEnd() {
        var app = at(Instant.parse("2026-08-10T06:00:00Z"));
        app.saveSchedule(new Schedule(LocalTime.of(9, 0), LocalTime.of(9, 0, 1), 1));
        app.setEnabled(true);
        at(Instant.parse("2026-08-10T07:00:02Z")).onAlarm();
        assert phone.visible() == null;
    }

    private void missingHour() {
        var now = Instant.parse("2026-03-08T05:00:00Z");
        var zone = java.time.ZoneId.of("America/New_York");
        var app = new Reminders(files, Clock.fixed(now, zone), phone);
        app.saveSchedule(new Schedule(LocalTime.of(2, 15), LocalTime.of(2, 45), 1));
        app.setEnabled(true);
        assert !phone.alarm.isBefore(Instant.parse("2026-03-09T06:15:00Z"));
        assert !phone.alarm.isAfter(Instant.parse("2026-03-09T06:45:00Z"));
    }

    private void clockCorrection() {
        var corrected = Instant.parse("2026-08-10T06:00:00Z");
        at(corrected.plus(Duration.ofDays(3))).setEnabled(true);
        at(corrected).recover();
        assert !phone.alarm.isBefore(Instant.parse("2026-08-10T07:00:00Z"));
        assert !phone.alarm.isAfter(Instant.parse("2026-08-10T19:00:00Z"));
    }

    private void spacingAtMidnight() {
        var app = at(Instant.parse("2026-08-10T21:58:00Z"));
        app.saveSchedule(new Schedule(LocalTime.MIDNIGHT, LocalTime.of(23, 59), 100));
        app.setEnabled(true);
        Instant due = phone.alarm;
        at(due).onAlarm();
        assert Duration.between(due, phone.alarm).toMinutes() >= 15;
    }
}
