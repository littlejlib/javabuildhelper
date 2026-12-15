package littlejlib.javabuildhelper.check;

import static java.util.stream.Collectors.joining;
import static littlejlib.javabuildhelper.Json.q;

import java.nio.file.Path;
import java.util.List;

/** Findings as text for the agent (worst first, each with its guide topic) or as JSON for a script. */
final class Report {

    private Report() { }

    static void text(Path pom, List<Finding> findings) {
        System.out.println("check " + pom);
        findings.stream().sorted((a, b) -> a.level().compareTo(b.level())).forEach(f ->
                System.out.println(String.format("%-5s %s  (javabuildhelper guide %s)", f.level(), f.what(), f.topic())));
        var rules = findings.stream().filter(f -> f.level() == Level.RULE).count();
        var warns = findings.stream().filter(f -> f.level() == Level.WARN).count();
        System.out.println(rules + " rule(s) broken, " + warns + " warning(s)");
    }

    static String json(Path pom, List<Finding> findings) {
        return "{\"pom\":" + q(pom.toString()) + ",\"findings\":[" + findings.stream()
                .map(f -> "{\"level\":" + q(f.level().name()) + ",\"what\":" + q(f.what()) + ",\"topic\":" + q(f.topic()) + "}")
                .collect(joining(",")) + "]}";
    }
}
