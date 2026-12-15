package littlejlib.javabuildhelper.self;

import java.util.concurrent.Callable;
import jarrunner.jr.apputils.Install;
import littlejlib.javabuildhelper.Os;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "uninstall", mixinStandardHelpOptions = true,
        description = "Remove what 'javabuildhelper install' put in place, the Claude Code memory file and import included. The journal and settings in ~/littlejlib/javabuildhelper stay.")
public class UninstallCmd implements Callable<Integer> {

    @Option(names = "--keep-claude", description = "Leave the Claude Code memory file and import in place.")
    boolean keepClaude;

    @Override
    public Integer call() throws Exception {
        var code = 0;
        if (Os.windows()) {
            var r = Install.uninstall("javabuildhelper", System.out::println);
            r.problems().forEach(p -> System.err.println("javabuildhelper: " + p));
            code = r.problems().isEmpty() ? 0 : 1;
        } else {
            code = Posix.uninstall();
        }
        if (!keepClaude) System.out.println(ClaudeCode.unwire(ClaudeCode.configDir()));
        return code;
    }
}
