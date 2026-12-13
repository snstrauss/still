package app.still;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Each file is replaced atomically. All app entry points run on Android's main thread. */
final class LocalData {
    static Properties read(Path file) {
        Properties data = new Properties();
        if (Files.exists(file)) {
            try (var input = Files.newInputStream(file)) {
                data.load(input);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return data;
    }

    static void write(Path file, Properties data) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (var output = Files.newOutputStream(temp)) {
                data.store(output, null);
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
