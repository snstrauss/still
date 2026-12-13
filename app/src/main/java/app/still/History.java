package app.still;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.function.Function;

public final class History {
    private final Path directory;

    public History(Path files) {
        directory = files.resolve("history");
    }

    void record(Post post, Schedule schedule) {
        var data = new Properties();
        schedule.write(data);
        data.setProperty("id", post.id().toString());
        data.setProperty("postedAt", post.postedAt().toString());
        data.setProperty("prompt", post.prompt().text());
        if (post.prompt().image() != null) data.setProperty("image", post.prompt().image().toString());
        LocalData.write(file(post.id()), data);
    }

    private Post read(Properties data) {
        return new Post(UUID.fromString(data.getProperty("id")),
                Instant.parse(data.getProperty("postedAt")), new Prompt(data.getProperty("prompt"),
                        data.containsKey("image") ? UUID.fromString(data.getProperty("image")) : null));
    }

    public Schedule schedule(UUID id) {
        var data = LocalData.read(file(id));
        return data.containsKey("earliest") ? Schedule.read(data) : null;
    }

    public record Entry(Post post, Schedule schedule, Instant openedAt, Response response,
                        Instant respondedAt, List<Menu.Item> suggestions, String activity) {}

    public List<Entry> newestFirst() {
        var entries = readAll(data -> new Entry(read(data), Schedule.read(data), time(data, "openedAt"),
                response(data), time(data, "respondedAt"), suggestions(data), data.getProperty("activity")));
        entries.sort(Comparator.comparing((Entry entry) -> entry.post().postedAt()).reversed());
        return entries;
    }

    public List<Post> posts() {
        var posts = readAll(this::read);
        posts.sort(Comparator.comparing(Post::postedAt));
        return posts;
    }

    private <T> List<T> readAll(Function<Properties, T> decode) {
        var posts = new ArrayList<T>();
        if (!Files.exists(directory)) return posts;
        try (var files = Files.newDirectoryStream(directory, "*.properties")) {
            for (Path file : files) posts.add(decode.apply(LocalData.read(file)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return posts;
    }

    private Path file(UUID id) {
        return directory.resolve(id + ".properties");
    }

    Post open(UUID id, Instant now) {
        var data = LocalData.read(file(id));
        if (data.isEmpty() || data.containsKey("response")) return null;
        if (!data.containsKey("openedAt")) {
            data.setProperty("openedAt", now.toString());
            LocalData.write(file(id), data);
        }
        return read(data);
    }

    boolean answer(UUID id, Response choice, Instant now, List<Menu.Item> suggestions) {
        var data = LocalData.read(file(id));
        if (data.containsKey("response")) return false;
        data.setProperty("response", choice.name());
        data.setProperty("respondedAt", now.toString());
        for (int i = 0; i < suggestions.size(); i++) {
            var item = suggestions.get(i);
            data.setProperty("suggestion." + i, item.name());
            data.setProperty("course." + i, item.course().name());
        }
        LocalData.write(file(id), data);
        return true;
    }

    private Instant time(Properties data, String key) {
        String value = data.getProperty(key);
        return value == null ? null : Instant.parse(value);
    }

    public Instant openedAt(UUID id) {
        return time(LocalData.read(file(id)), "openedAt");
    }

    public Response response(UUID id) {
        return response(LocalData.read(file(id)));
    }

    private Response response(Properties data) {
        String value = data.getProperty("response");
        return value == null ? null : Response.valueOf(value);
    }

    public Instant respondedAt(UUID id) {
        return time(LocalData.read(file(id)), "respondedAt");
    }

    public List<Menu.Item> suggestions(UUID id) {
        return suggestions(LocalData.read(file(id)));
    }

    private List<Menu.Item> suggestions(Properties data) {
        var offered = new ArrayList<Menu.Item>();
        for (int i = 0; data.containsKey("suggestion." + i); i++) {
            offered.add(new Menu.Item(data.getProperty("suggestion." + i),
                    Menu.Course.valueOf(data.getProperty("course." + i))));
        }
        return offered;
    }

    boolean choose(UUID id, String name) {
        var data = LocalData.read(file(id));
        if (!Response.CHANGE.name().equals(data.getProperty("response")) || data.containsKey("activity")) {
            return false;
        }
        data.setProperty("activity", name);
        LocalData.write(file(id), data);
        return true;
    }

    public String activity(UUID id) {
        return LocalData.read(file(id)).getProperty("activity");
    }
}
