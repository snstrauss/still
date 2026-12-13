package app.still;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import app.still.Menu.Item;
import static app.still.Menu.Course.*;

public class MenuTest {
    public static void main(String[] args) {
        Path root = Path.of(args[0]);
        editMenu(root.resolve("edit"));
        smallMenu(root.resolve("small"));
        mixedMenu(root.resolve("mixed"));
        chooseSuggestion(root.resolve("choose"));
        emptyMenu(root.resolve("empty"));
        saveOneOff(root.resolve("save"));
        keepExistingCourse(root.resolve("existing"));
    }

    private static void editMenu(Path files) {
        Menu menu = new Menu(files);
        assert menu.items().isEmpty();
        Item walk = new Item("Walk", SNACK);
        Item read = new Item("Read a chapter", MAIN);
        assert menu.save(null, walk);
        assert menu.save(null, read);
        Item hike = new Item("Walk to the lake", MAIN);
        assert menu.save(walk, hike);
        assert !menu.save(null, new Item("  WALK to the lake ", DESSERT));
        assert new Menu(files).items().equals(List.of(read, hike));
    }

    private static UUID change(Path files) {
        var clock = new ResponseTest.TestClock();
        var phone = new RemindersTest.Phone();
        var app = new Reminders(files, clock, phone);
        app.setEnabled(true);
        clock.now = phone.alarm;
        app.onAlarm();
        UUID id = phone.visible().id();
        Reminder reminder = app.open(id);
        clock.now = clock.now.plusSeconds(3);
        assert reminder.respond(Response.CHANGE);
        assert phone.visible() == null;
        return id;
    }

    private static void smallMenu(Path files) {
        Menu menu = new Menu(files);
        Item tea = new Item("Make tea", SNACK);
        Item draw = new Item("Sketch", MAIN);
        assert menu.save(null, tea);
        assert menu.save(null, draw);
        UUID id = change(files);
        assert menu.save(draw, new Item("Paint", MAIN));
        History history = new History(files);
        assert history.response(id) == Response.CHANGE;
        var offered = history.suggestions(id);
        assert offered.size() == 2 && offered.containsAll(List.of(tea, draw));
        assert history.activity(id) == null;
    }

    private static void mixedMenu(Path files) {
        Menu menu = new Menu(files);
        assert menu.save(null, new Item("Make tea", SNACK));
        assert menu.save(null, new Item("Sketch", MAIN));
        assert menu.save(null, new Item("Cycle", MAIN));
        assert menu.save(null, new Item("Watch a show", DESSERT));
        var seen = new HashSet<Item>();
        boolean withoutDessert = false;
        for (int i = 0; i < 128; i++) {
            var offered = new History(files).suggestions(change(files));
            assert new HashSet<>(offered).size() == 3 && offered.size() == 3;
            assert menu.items().containsAll(offered);
            assert offered.stream().anyMatch(item -> item.course() == SNACK);
            assert offered.stream().anyMatch(item -> item.course() == MAIN);
            withoutDessert |= offered.stream().noneMatch(item -> item.course() == DESSERT);
            seen.addAll(offered);
            if (seen.containsAll(menu.items()) && withoutDessert) break;
        }
        assert seen.containsAll(menu.items()) && withoutDessert;
    }

    private static void chooseSuggestion(Path files) {
        Menu menu = new Menu(files);
        Item read = new Item("Read a chapter", MAIN);
        assert menu.save(null, read);
        UUID id = change(files);
        History history = new History(files);
        assert history.suggestions(id).equals(List.of(read));
        assert menu.choose(id, read);
        assert new History(files).activity(id).equals("Read a chapter");
    }

    private static void emptyMenu(Path files) {
        Menu menu = new Menu(files);
        History history = new History(files);
        UUID id = change(files);
        assert history.response(id) == Response.CHANGE;
        assert history.suggestions(id).isEmpty();
        assert history.activity(id) == null;
        assert menu.oneOff(id, "  Call Dad  ", null);
        assert new History(files).activity(id).equals("Call Dad");
        assert new Menu(files).items().isEmpty();
    }

    private static void saveOneOff(Path files) {
        Menu menu = new Menu(files);
        UUID id = change(files);
        assert menu.oneOff(id, "Play a game", DESSERT);
        assert !menu.oneOff(id, "Tea", SNACK);
        var history = new History(files);
        assert history.activity(id).equals("Play a game");
        assert history.suggestions(id).isEmpty();
        assert new Menu(files).items().equals(List.of(new Item("Play a game", DESSERT)));
    }

    private static void keepExistingCourse(Path files) {
        Menu menu = new Menu(files);
        Item swim = new Item("Swim", MAIN);
        assert menu.save(null, swim);
        UUID id = change(files);
        assert !menu.oneOff(id, "swim", DESSERT);
        assert menu.oneOff(id, "Swim", null);
        assert new Menu(files).items().equals(List.of(swim));
        assert new History(files).activity(id).equals("Swim");
    }
}
