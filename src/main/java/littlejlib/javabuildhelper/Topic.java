package littlejlib.javabuildhelper;

import static java.util.stream.Collectors.joining;

import java.util.Arrays;

/** The guide's topics; each is a markdown resource named after it (PRIVATE_REPOS is private-repos.md). */
public enum Topic {
    DECIDE, CONVERT, ENTRY, POM, ENV, METADATA, JAVAFX, TEST, MEASURE, TRAPS, JRAPPS, RELEASE, MACOS, PRIVATE_REPOS, CI;

    String file() {
        return name().toLowerCase().replace('_', '-');
    }

    static Topic of(String typed) {
        var wanted = typed.strip().toLowerCase().replace('_', '-');
        return Arrays.stream(values()).filter(t -> t.file().equals(wanted)).findFirst().orElse(null);
    }

    static String names() {
        return Arrays.stream(values()).map(Topic::file).collect(joining(", "));
    }
}
