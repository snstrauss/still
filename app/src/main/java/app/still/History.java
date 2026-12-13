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
        data.setProperty("prompt", post.prompt());
        if (post.image() != null) data.setProperty("image", post.image().toString());
        LocalData.write(file(post.id()), data);
    }

    private Post read(Properties data) {
        return new Post(UUID.fromString(data.getProperty("id")),
                Instant.parse(data.getProperty("postedAt")), data.getProperty("prompt"),
                data.containsKey("image") ? UUID.fromString(data.getProperty("image")) : null);
    }

    public Schedule schedule(UUID id) {
        var data = LocalData.read(file(id));
        return data.containsKey("earliest") ? Schedule.read(data) : null;
    }

    public List<Post> posts() {
        var posts = new ArrayList<Post>();
        if (!Files.exists(directory)) return posts;
        try (var files = Files.newDirectoryStream(directory, "*.properties")) {
            for (Path file : files) posts.add(read(LocalData.read(file)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        posts.sort(Comparator.comparing(Post::postedAt));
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

    boolean answer(UUID id, Response choice, Instant now) {
        var data = LocalData.read(file(id));
        if (data.containsKey("response")) return false;
        data.setProperty("response", choice.name());
        data.setProperty("respondedAt", now.toString());
        LocalData.write(file(id), data);
        return true;
    }

    private Instant time(UUID id, String key) {
        String value = LocalData.read(file(id)).getProperty(key);
        return value == null ? null : Instant.parse(value);
    }

    public Instant openedAt(UUID id) {
        return time(id, "openedAt");
    }

    public Response response(UUID id) {
        String value = LocalData.read(file(id)).getProperty("response");
        return value == null ? null : Response.valueOf(value);
    }

    public Instant respondedAt(UUID id) {
        return time(id, "respondedAt");
    }
}
