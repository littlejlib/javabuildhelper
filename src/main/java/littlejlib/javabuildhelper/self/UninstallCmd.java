package littlejlib.javabuildhelper.self;

import java.util.concurrent.Callable;
import jarrunner.jr.apputils.Install;
import picocli.CommandLine.Command;

@Command(name = "uninstall", mixinStandardHelpOptions = true,
        description = "Remove what 'javabuildhelper install' put in place. The journal and settings in ~/littlejlib/javabuildhelper stay.")
public class UninstallCmd implements Callable<Integer> {

    @Override
    public Integer call() {
        var r = Install.uninstall("javabuildhelper", System.out::println);
        r.problems().forEach(p -> System.err.println("javabuildhelper: " + p));
        return r.problems().isEmpty() ? 0 : 1;
    }
}
