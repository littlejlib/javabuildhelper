package littlejlib.javabuildhelper;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** The machine's private notes (settings key guide.local), printed after a topic so the agent sees them with it. */
final class MachineNotes {

    private MachineNotes() { }

    static List<Path> files() {
        return Settings.load().list("guide.local").stream().map(Path::of).toList();
    }

    static void print() {
        for (var f : files()) {
            System.out.println();
            System.out.println("MACHINE NOTES: " + f);
            System.out.println();
            try {
                System.out.println(Files.readString(f, UTF_8));
            } catch (java.nio.file.NoSuchFileException e) {
                System.out.println("(not found: fix guide.local in " + Settings.file() + ")");
            } catch (IOException e) {
                System.out.println("(could not read: " + e + ")");
            }
        }
    }

    static void summary() {
        var f = files();
        System.out.println();
        System.out.println(f.isEmpty()
                ? "MACHINE NOTES: none configured (" + Settings.file() + ", key guide.local)"
                : "MACHINE NOTES: " + f.size() + " file(s), printed after every topic: " + f);
    }
}
