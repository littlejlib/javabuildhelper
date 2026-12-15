package littlejlib.javabuildhelper.self;

import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "claude", mixinStandardHelpOptions = true,
        description = "Make Claude Code aware of javabuildhelper: write javabuildhelper.md into its config folder (CLAUDE_CONFIG_DIR, else ~/.claude) and import it from CLAUDE.md, so every new session runs this tool first. install does this unless given --no-claude. Sessions already running read CLAUDE.md only when they start.")
public class ClaudeCmd implements Callable<Integer> {

    @Option(names = "--remove", description = "Take the import line and the memory file out again.")
    boolean remove;

    @Override
    public Integer call() throws Exception {
        var dir = ClaudeCode.configDir();
        System.out.println(remove ? ClaudeCode.unwire(dir) : ClaudeCode.wire(dir));
        return 0;
    }
}
