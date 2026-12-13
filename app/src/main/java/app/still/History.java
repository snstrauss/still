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
        LocalData.write(directory.resolve(post.id() + ".properties"), data);
    }

    private Post read(Path file) {
        var data = LocalData.read(file);
        return new Post(UUID.fromString(data.getProperty("id")),
                Instant.parse(data.getProperty("postedAt")), data.getProperty("prompt"));
    }

    public Schedule schedule(UUID id) {
        var data = LocalData.read(directory.resolve(id + ".properties"));
        return data.containsKey("earliest") ? Schedule.read(data) : null;
    }

    public List<Post> posts() {
        var posts = new ArrayList<Post>();
        if (!Files.exists(directory)) return posts;
        try (var files = Files.newDirectoryStream(directory, "*.properties")) {
            for (Path file : files) posts.add(read(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        posts.sort(Comparator.comparing(Post::postedAt));
        return posts;
    }
}
