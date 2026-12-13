package app.still;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;

public class ResponseTest {
    static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-08-10T08:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        public Instant instant() { return now; }
    }

    private final TestClock clock = new TestClock();
    private final RemindersTest.Phone phone = new RemindersTest.Phone();
    private final Path files;
    private final Reminders app;
    private final UUID id;

    private ResponseTest(Path files) {
        this.files = files;
        app = new Reminders(files, clock, phone);
        app.setEnabled(true);
        clock.now = phone.alarm;
        app.onAlarm();
        id = phone.visible().id();
        clock.now = clock.now.plusSeconds(15);
    }

    public static void main(String[] args) {
        Path root = Path.of(args[0]);
        new ResponseTest(root.resolve("leave")).openAndLeave();
        new ResponseTest(root.resolve("pause")).pauseBeforeBothChoices();
        new ResponseTest(root.resolve("keep")).answer(Response.KEEP);
        new ResponseTest(root.resolve("change")).answer(Response.CHANGE);
        new ResponseTest(root.resolve("repeat")).firstAnswerStands();
    }

    private void pauseBeforeBothChoices() {
        Reminder reminder = app.open(id);
        assert reminder.pauseMillis() == 3000;
        clock.now = clock.now.plusMillis(2999);
        assert reminder.pauseMillis() > 0;
        assert !reminder.respond(Response.KEEP);
        assert !reminder.respond(Response.CHANGE);
        assert new History(files).response(id) == null;
        assert phone.visible() != null;
        clock.now = clock.now.plusMillis(1);
        assert reminder.pauseMillis() == 0;
    }

    private void answer(Response choice) {
        Reminder reminder = app.open(id);
        clock.now = clock.now.plusSeconds(4);
        assert reminder.respond(choice);
        History history = new History(files);
        assert history.response(id) == choice;
        assert history.respondedAt(id).equals(clock.now);
        assert phone.visible() == null;
    }

    private void firstAnswerStands() {
        Instant firstOpen = clock.now;
        Reminder first = app.open(id);
        clock.now = clock.now.plusSeconds(1);
        Reminder second = new Reminders(files, clock, phone).open(id);
        clock.now = clock.now.plusSeconds(3);
        Instant firstAnswer = clock.now;
        assert first.respond(Response.CHANGE);
        clock.now = clock.now.plusSeconds(5);
        assert !second.respond(Response.KEEP);
        assert app.open(id) == null;
        History history = new History(files);
        assert history.response(id) == Response.CHANGE;
        assert history.respondedAt(id).equals(firstAnswer);
        assert history.openedAt(id).equals(firstOpen);
    }

    private void openAndLeave() {
        Reminder reminder = app.open(id);
        assert reminder.post().equals(phone.visible());
        History history = new History(files);
        assert history.openedAt(id).equals(clock.now);
        assert history.response(id) == null;
        assert history.respondedAt(id) == null;
    }
}
