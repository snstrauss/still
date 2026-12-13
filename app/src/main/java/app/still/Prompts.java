package app.still;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

public final class Prompts {
    private final Path file;
    private final Path images;

    public Prompts(Path files) {
        file = files.resolve("prompts.properties");
        images = files.resolve("images");
    }

    public List<Prompt> all() {
        Properties data = LocalData.read(file);
        List<Prompt> prompts = new ArrayList<>();
        for (int i = 0; i == 0 || data.containsKey("text." + i); i++) {
            String text = data.getProperty("text." + i, "Do I still want to be doing this?");
            String image = data.getProperty("image." + i);
            prompts.add(new Prompt(text, image == null ? null : UUID.fromString(image)));
        }
        return prompts;
    }

    public void edit(int index, Prompt prompt) {
        Properties data = LocalData.read(file);
        data.setProperty("text." + index, prompt.text());
        if (prompt.image() == null) data.remove("image." + index);
        else data.setProperty("image." + index, prompt.image().toString());
        LocalData.write(file, data);
    }

    public void add(Prompt prompt) {
        edit(all().size(), prompt);
    }

    // Image IDs are immutable so editing a prompt never replaces a posted photo.
    public UUID saveImage(byte[] bytes) throws IOException {
        UUID id = UUID.randomUUID();
        Files.createDirectories(images);
        Files.write(image(id), bytes, StandardOpenOption.CREATE_NEW);
        return id;
    }

    public Path image(UUID id) {
        return images.resolve(id.toString());
    }

    // Draw without replacement. New prompts join the current round.
    int nextIndex(int count) {
        Properties data = LocalData.read(file);
        List<Integer> remaining = new ArrayList<>();
        for (int i = 0; i < count; ++i) {
            if (!data.containsKey("shown." + i)) remaining.add(i);
        }
        if (remaining.isEmpty()) {
            int last = Integer.parseInt(data.getProperty("last"));
            for (int i = 0; i < count; i++) {
                if (i != last || count == 1) remaining.add(i);
            }
        }
        Collections.shuffle(remaining);
        return remaining.get(0);
    }

    void posted(int index) {
        Properties data = LocalData.read(file);
        if (data.containsKey("shown." + index)) {
            data.keySet().removeIf(key -> key.toString().startsWith("shown."));
        }
        data.setProperty("shown." + index, "true");
        data.setProperty("last", String.valueOf(index));
        LocalData.write(file, data);
    }
}
