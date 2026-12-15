package littlejlib.javabuildhelper.env;

import java.nio.file.Path;
import java.util.concurrent.Callable;
import littlejlib.javabuildhelper.Os;
import littlejlib.javabuildhelper.Settings;
import picocli.CommandLine.Command;

@Command(name = "env", mixinStandardHelpOptions = true,
        description = "Find GraalVM (25.4 or newer) and the C toolchain a native build needs on this OS, and say what is wrong. Changes nothing. Exit 1 when a build could not run.")
public class EnvCmd implements Callable<Integer> {

    @Override
    public Integer call() {
        var settings = Settings.load();
        var all = Graal.all(settings);
        var pick = Graal.pick(settings, all);
        System.out.println("OS     " + Os.name());
        System.out.println("GraalVM installs found (by their release file, not their folder name):");
        if (all.isEmpty()) System.out.println("  none");
        for (var g : all)
            System.out.println((g.equals(pick) ? "  USE  " : "       ") + g.version() + "  " + g.implementor() + "  " + g.home()
                    + (g.wanted() ? "" : "   (older than " + Graal.WANTED + ": not used)"));
        var global = System.getenv("GRAALVM_HOME");
        var globalGraal = global == null ? null : Graal.at(Path.of(global));
        if (global != null && (globalGraal == null || !globalGraal.equals(pick)))
            System.out.println("NOTE   GRAALVM_HOME=" + global + " is not the one to build with; a build sets its own for that process (guide env)");
        if (pick == null)
            System.out.println("MISSING  GraalVM " + Graal.WANTED + " or newer: install it (guide env) or set graalvm.home in " + Settings.file());
        var cc = Toolchain.found(settings);
        System.out.println(cc == null ? "MISSING  " + Toolchain.missing() : "C      " + cc);
        var free = Memory.freeMb();
        System.out.println("RAM    " + (free < 0 ? "unknown" : free + " MB free")
                + (free >= 0 && free < Memory.LOW_MB ? "  LOW: a native build will make this machine swap; build it on a GitHub runner instead (javabuildhelper guide ci)" : ""));
        return pick != null && cc != null ? 0 : 1;
    }
}
