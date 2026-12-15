package littlejlib.javabuildhelper.self;

import java.util.concurrent.Callable;
import jarrunner.jr.apputils.UpdateResult;
import jarrunner.jr.apputils.Updater;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "update", mixinStandardHelpOptions = true,
        description = "Move javabuildhelper, and with it the guide, to the newest release.",
        footer = {"", "--check only says whether a newer release exists: exit 0 current, 10 newer, 1 error."})
public class UpdateCmd implements Callable<Integer> {

    @Option(names = "--check", description = "Only say whether a newer release exists; install nothing.")
    boolean check;

    @Override
    public Integer call() {
        var r = check ? Updater.check() : Updater.update();
        System.out.println(r.message());
        if (r.status() == UpdateResult.Status.NEWER) return check ? 10 : 1;
        return r.ok() ? 0 : 1;
    }
}
