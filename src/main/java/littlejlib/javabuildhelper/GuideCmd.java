package littlejlib.javabuildhelper;

import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

@Command(name = "guide", mixinStandardHelpOptions = true,
        description = "Print one topic of the guide, then this machine's notes. Without a topic: the page for the coding agent.")
public class GuideCmd implements Callable<Integer> {

    @Parameters(arity = "0..1", paramLabel = "<topic>", description = "A topic name, as listed on the no-argument page.")
    String topic;

    @Override
    public Integer call() {
        if (topic == null) {
            System.out.print(Guide.text("index"));
            MachineNotes.summary();
            return 0;
        }
        var t = Topic.of(topic);
        if (t == null) {
            System.err.println("no topic '" + topic + "'. Topics: " + Topic.names());
            return 2;
        }
        System.out.print(Guide.text(t.file()));
        MachineNotes.print();
        return 0;
    }
}
