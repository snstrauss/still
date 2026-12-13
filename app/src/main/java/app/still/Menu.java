package app.still;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class Menu {
    public enum Course {
        SNACK("Snack"), MAIN("Main course"), DESSERT("Dessert");

        public final String label;

        Course(String label) { this.label = label; }
    }

    public record Item(String name, Course course) {
        public Item {
            name = name.strip();
            if (name.isEmpty()) throw new IllegalArgumentException("Enter an activity");
        }
    }

    private final Path file;
    private final History history;

    public Menu(Path files) {
        file = files.resolve("menu.properties");
        history = new History(files);
    }

    public List<Item> items() {
        var data = LocalData.read(file);
        return data.stringPropertyNames().stream()
                .map(name -> new Item(name, Course.valueOf(data.getProperty(name))))
                .sorted(Comparator.comparing(Item::course).thenComparing(Item::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Pass null for a new activity. Names identify activities across courses. */
    public boolean save(Item original, Item item) {
        var data = LocalData.read(file);
        if (original != null && !data.remove(original.name(), original.course().name())) return false;
        if (data.stringPropertyNames().stream().anyMatch(item.name()::equalsIgnoreCase)) return false;
        data.setProperty(item.name(), item.course().name());
        LocalData.write(file, data);
        return true;
    }

    List<Item> suggest() {
        var pool = new ArrayList<>(items());
        Collections.shuffle(pool);
        var offered = new ArrayList<Item>();
        for (Course course : List.of(Course.SNACK, Course.MAIN)) {
            pool.stream().filter(item -> item.course() == course).findFirst().ifPresent(offered::add);
        }
        pool.removeAll(offered);
        // Usually fill from the other courses first. Small menus still use every option.
        boolean dessertFirst = ThreadLocalRandom.current().nextInt(4) == 0;
        pool.sort(Comparator.comparing(item -> (item.course() == Course.DESSERT) != dessertFirst));
        offered.addAll(pool.subList(0, Math.min(pool.size(), 3 - offered.size())));
        return offered;
    }

    public boolean choose(UUID id, Item suggestion) {
        return history.suggestions(id).contains(suggestion) && history.choose(id, suggestion.name());
    }

    public boolean oneOff(UUID id, String name, Course saveTo) {
        if (saveTo != null && items().stream().anyMatch(item -> item.name().equalsIgnoreCase(name.strip()))) {
            return false;
        }
        if (name.isBlank() || !history.choose(id, name.strip())) return false;
        if (saveTo != null) save(null, new Item(name, saveTo));
        return true;
    }
}
