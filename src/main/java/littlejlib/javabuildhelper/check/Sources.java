package littlejlib.javabuildhelper.check;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** The project's Java sources under a folder (src/main/java, src/native/java), read as text. */
record Sources(Path root, List<Path> files) {

    static Sources under(Path project, String folder) {
        var root = project.resolve(folder);
        if (!Files.isDirectory(root)) return new Sources(root, List.of());
        try (var walk = Files.find(root, 64, (p, a) -> a.isRegularFile() && p.toString().endsWith(".java"))) {
            return new Sources(root, walk.sorted().toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String text(Path file) {
        try {
            return Files.readString(file, UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The newest modification time of any file under the project's src folder, or 0. */
    static long newest(Path project) {
        var src = project.resolve("src");
        if (!Files.isDirectory(src)) return 0;
        try (var walk = Files.find(src, 64, (p, a) -> a.isRegularFile())) {
            return walk.mapToLong(p -> p.toFile().lastModified()).max().orElse(0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
