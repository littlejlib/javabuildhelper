package littlejlib.javabuildhelper.measure;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import littlejlib.javabuildhelper.Os;
import littlejlib.javabuildhelper.Settings;
import littlejlib.javabuildhelper.env.Memory;
import littlejlib.javabuildhelper.journal.Journal;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

@Command(name = "measure", mixinStandardHelpOptions = true,
        description = "Time a command from process start to exit: one warm-up, then N runs, best, average and worst, next to this machine's floor (a trivial process timed the same way; settings key measure.floor) and the free RAM. Everything after <exe> is passed to it untouched. Paste the block into the PRP; it is journaled too.")
public class MeasureCmd implements Callable<Integer> {

    @Option(names = "--runs", defaultValue = "5", description = "Runs after the warm-up (default ${DEFAULT-VALUE}; more on a noisy machine).")
    int runs;

    @Parameters(arity = "1..*", paramLabel = "<exe> [args]", description = "The command to time.")
    List<String> command;

    @Override
    public Integer call() throws Exception {
        var floorCmd = Settings.load().list("measure.floor");
        if (floorCmd.isEmpty()) floorCmd = Os.windows() ? List.of("cmd.exe", "/c", "exit", "0") : List.of("true");
        var subject = Timing.of(command, runs);
        var floor = Timing.of(floorCmd, runs);
        var free = Memory.freeMb();
        var what = String.join(" ", command);
        System.out.println("measure  " + what + "   ("
                + ZonedDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm xxx")) + ", " + Os.name() + ", " + runs + " runs after one warm-up)");
        System.out.println("  this:   " + subject + (subject.exit() != 0 ? "   exit " + subject.exit() : ""));
        System.out.println("  floor:  " + floor + "   (" + String.join(" ", floorCmd) + ")");
        System.out.println("  above the floor: " + (subject.best() - floor.best()) + " ms (best against best)");
        System.out.println("  RAM: " + (free < 0 ? "unknown" : free + " MB free") + ". Never measure while a native build runs; compare only numbers from one session.");
        Journal.record("measure", what + ": best " + subject.best() + " ms, floor " + floor.best() + " ms",
                Map.of("command", what, "best", subject.best(), "average", subject.average(), "worst", subject.worst(),
                        "floor", String.join(" ", floorCmd), "floorBest", floor.best(), "runs", runs, "freeMb", free));
        return 0;
    }
}
