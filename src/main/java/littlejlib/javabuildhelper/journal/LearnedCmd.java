package littlejlib.javabuildhelper.journal;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

@Command(name = "learned", mixinStandardHelpOptions = true,
        description = "Record what surprised you (a trap and its fix) in the journal, so the next agent does not rediscover it. The learnings are reviewed into the guide; --reviewed <id> marks one as done.")
public class LearnedCmd implements Callable<Integer> {

    @Parameters(arity = "0..*", paramLabel = "<text>", description = "What happened and the fix, in one or two sentences.")
    List<String> text;

    @Option(names = "--project", paramLabel = "<dir>", description = "The project it happened in.")
    Path project;

    @Option(names = "--reviewed", paramLabel = "<id>", description = "Mark a learning as moved into the guide (or rejected, with the reason as text).")
    String reviewed;

    @Override
    public Integer call() {
        var words = text == null ? "" : String.join(" ", text).strip();
        if (reviewed != null) {
            Journal.record("reviewed", words.isEmpty() ? "reviewed " + reviewed : words, Map.of("id", reviewed));
            System.out.println("marked " + reviewed + " as reviewed");
            return 0;
        }
        if (words.isEmpty()) {
            System.err.println("say what happened and the fix: javabuildhelper learned \"<text>\"");
            return 2;
        }
        var id = Journal.newId();
        Journal.record("learned", words, Map.of("id", id,
                "project", project == null ? "" : project.toAbsolutePath().normalize().toString()));
        System.out.println("recorded learning " + id + " in " + Journal.file() + " (" + Journal.unreviewed().size() + " unreviewed)");
        return 0;
    }
}
