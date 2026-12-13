package app.still;

import java.nio.file.Path;
import java.util.List;

public class HistoryTest {
    public static void main(String[] args) {
        Path files = Path.of(args[0]);
        Phone phone = new Phone();
        Reminders app = phone.start(files);
        var schedule = app.schedule();
        var menu = new Menu(files);
        var tea = new Menu.Item("Make tea", Menu.Course.SNACK);
        assert menu.save(null, tea);
        var unopened = phone.deliver(files);
        var unanswered = phone.deliver(files);
        app.open(unanswered.id());
        var changed = phone.deliver(files);
        var reminder = app.open(changed.id());
        phone.clock.now = phone.clock.now.plusSeconds(3);
        assert reminder.respond(Response.CHANGE);
        assert menu.choose(changed.id(), tea);
        assert menu.save(tea, new Menu.Item("Coffee", Menu.Course.MAIN));
        new Prompts(files).edit(0, new Prompt("Something else?", null));

        var entries = new History(files).newestFirst();
        assert entries.size() == 3;
        var latest = entries.get(0);
        assert latest.post().equals(changed);
        assert latest.schedule().equals(schedule);
        assert latest.openedAt().equals(changed.postedAt());
        assert latest.respondedAt().equals(phone.clock.now);
        assert latest.response() == Response.CHANGE;
        assert latest.suggestions().equals(List.of(tea));
        assert latest.activity().equals("Make tea");
        assert entries.get(1).openedAt().equals(unanswered.postedAt());
        assert entries.get(1).response() == null;
        assert entries.get(2).post().equals(unopened);
        assert entries.get(2).openedAt() == null;
    }
}
