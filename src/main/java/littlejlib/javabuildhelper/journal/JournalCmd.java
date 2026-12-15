package littlejlib.javabuildhelper.journal;

import java.util.concurrent.Callable;
import littlejlib.javabuildhelper.Json;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "journal", mixinStandardHelpOptions = true,
        description = "Show the journal: the builds, measurements, checks, crashes and learnings recorded on this machine, newest last.")
public class JournalCmd implements Callable<Integer> {

    @Option(names = "--last", defaultValue = "20", description = "How many entries (default ${DEFAULT-VALUE}).")
    int last;

    @Option(names = "--learned", description = "Only the learnings not yet reviewed into the guide.")
    boolean learned;

    @Override
    public Integer call() {
        var lines = learned ? Journal.unreviewed() : Journal.lines();
        System.out.println("journal " + Journal.file() + (learned ? " (unreviewed learnings)" : ""));
        if (lines.isEmpty()) System.out.println("  (empty)");
        for (var l : lines.subList(Math.max(0, lines.size() - last), lines.size())) {
            var id = Json.field(l, "id");
            System.out.println("  " + Json.field(l, "time") + "  " + String.format("%-8s", Json.field(l, "kind"))
                    + (id != null && learned ? id + "  " : "") + Json.field(l, "text"));
        }
        return 0;
    }
}
