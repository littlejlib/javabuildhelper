package littlejlib.javabuildhelper;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.Callable;
import littlejlib.javabuildhelper.check.CheckCmd;
import littlejlib.javabuildhelper.env.BuildCmd;
import littlejlib.javabuildhelper.env.EnvCmd;
import littlejlib.javabuildhelper.journal.Journal;
import littlejlib.javabuildhelper.journal.JournalCmd;
import littlejlib.javabuildhelper.journal.LearnedCmd;
import littlejlib.javabuildhelper.measure.MeasureCmd;
import littlejlib.javabuildhelper.self.ClaudeCmd;
import littlejlib.javabuildhelper.self.InstallCmd;
import littlejlib.javabuildhelper.self.UninstallCmd;
import littlejlib.javabuildhelper.self.UpdateCmd;
import picocli.CommandLine;
import picocli.CommandLine.Command;

/** No arguments: the page for the coding agent. Everything else is a verb. */
@Command(name = "javabuildhelper", mixinStandardHelpOptions = true, versionProvider = Version.class,
        description = "How to build, ship and update a Java app that runs through jr: as a jar, or as a GraalVM native library jr runs in its own process.",
        footer = {"", "Coding agents: run javabuildhelper with no arguments first, then javabuildhelper guide <topic>."},
        subcommands = {GuideCmd.class, CheckCmd.class, EnvCmd.class, BuildCmd.class, MeasureCmd.class,
                LearnedCmd.class, JournalCmd.class, InstallCmd.class, UpdateCmd.class, UninstallCmd.class, ClaudeCmd.class})
public class Main implements Callable<Integer> {

    public static void main(String[] args) {
        System.exit(run(args));
    }

    /** The exit code; the native library's jr_main returns it to the launcher. Plain text: agents read it through pipes. */
    public static int run(String[] args) {
        var cli = new CommandLine(new Main()).setColorScheme(CommandLine.Help.defaultColorScheme(CommandLine.Help.Ansi.OFF));
        cli.getSubcommands().get("measure").setStopAtPositional(true);   // measure app.exe --version: --version is app.exe's
        cli.setExecutionExceptionHandler((e, line, parsed) -> crash(e, args));
        try {
            return cli.execute(args);
        } catch (Throwable t) {   // an Error (a missing native registration, out of memory) never reaches picocli's handler
            return crash(t, args);
        }
    }

    static int crash(Throwable e, String[] args) {
        var top = e.getStackTrace().length > 0 ? e.getStackTrace()[0].toString() : "";
        Journal.record("crash", e + " at " + top, Map.of("args", String.join(" ", Arrays.asList(args)), "exception", e.toString(), "at", top));
        System.err.println("javabuildhelper crashed (journaled; see javabuildhelper journal): " + e);
        e.printStackTrace();
        return 70;
    }

    @Override
    public Integer call() {
        System.out.print(Guide.text("index"));
        MachineNotes.summary();
        var learned = Journal.unreviewed().size();
        if (learned > 0) System.out.println("LEARNINGS: " + learned + " not yet reviewed into the guide (javabuildhelper journal --learned)");
        return 0;
    }
}
