package littlejlib.javabuildhelper.self;

import java.nio.file.Path;
import java.util.concurrent.Callable;
import jarrunner.jr.apputils.Install;
import jarrunner.jr.apputils.JrApp;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "install", mixinStandardHelpOptions = true,
        description = "Install this javabuildhelper for this user, on PATH, no administrator rights. Run it from the downloaded executable.",
        footer = {"", "Windows: curl.exe -fLo javabuildhelper.exe https://github.com/littlejlib/javabuildhelper/releases/latest/download/javabuildhelper.exe",
                "         .\\javabuildhelper.exe install", "Update later with: javabuildhelper update"})
public class InstallCmd implements Callable<Integer> {

    @Option(names = "--no-path", description = "Do not touch the user PATH.")
    boolean noPath;

    @Option(names = "--dir", paramLabel = "<folder>", description = "Install into this folder instead of the standard one.")
    Path dir;

    @Override
    public Integer call() {
        if (JrApp.exe().isEmpty()) {
            System.err.println("install runs from the javabuildhelper executable, not from a jar: "
                    + "https://github.com/littlejlib/javabuildhelper/releases/latest");
            return 1;
        }
        var install = Install.app("javabuildhelper").displayName("javabuildhelper")
                .description("how to build, ship and update Java apps that run through jr").menuShortcut(false).onPath(!noPath);
        var r = (dir == null ? install : install.installDir(dir.toAbsolutePath())).run();
        r.problems().forEach(p -> System.err.println("javabuildhelper: " + p));
        if (!r.ok() || r.command() == null) return 1;
        System.out.println("javabuildhelper is installed in " + r.command().getParent() + (noPath ? "" : ". Open a new terminal to use it."));
        return 0;
    }
}
