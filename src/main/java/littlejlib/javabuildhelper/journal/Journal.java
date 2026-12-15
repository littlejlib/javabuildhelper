package littlejlib.javabuildhelper.journal;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import littlejlib.javabuildhelper.Json;
import littlejlib.javabuildhelper.Os;
import littlejlib.javabuildhelper.Settings;

/**
 * ~/littlejlib/javabuildhelper/journal.jsonl: one line per build, measure, check, crash and learning, so improvements
 * start from what actually happened. Local only; never published. Writing never fails the command that writes.
 */
public final class Journal {

    private Journal() { }

    public static Path file() {
        return Settings.file().resolveSibling("journal.jsonl");
    }

    /** Appends one entry; {@code text} is the one-line summary `journal` prints. */
    public static void record(String kind, String text, Map<String, ?> fields) {
        var line = new LinkedHashMap<String, Object>();
        line.put("time", OffsetDateTime.now().withNano(0).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        line.put("kind", kind);
        line.put("os", Os.name());
        line.put("text", text);
        line.putAll(fields);
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), Json.object(line) + "\n", UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException e) {
            System.err.println("(journal not written: " + e + ")");
        }
    }

    public static List<String> lines() {
        try {
            return Files.isRegularFile(file()) ? Files.readAllLines(file(), UTF_8) : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    /** Learnings not yet marked reviewed, oldest first. */
    public static List<String> unreviewed() {
        var all = lines();
        Set<String> reviewed = all.stream().filter(l -> "reviewed".equals(Json.field(l, "kind")))
                .map(l -> Json.field(l, "id")).collect(Collectors.toSet());
        var out = new ArrayList<String>();
        for (var l : all)
            if ("learned".equals(Json.field(l, "kind")) && !reviewed.contains(Json.field(l, "id"))) out.add(l);
        return out;
    }

    public static String newId() {
        return Long.toString(System.currentTimeMillis(), 36);
    }
}
