package littlejlib.javabuildhelper.self;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import littlejlib.javabuildhelper.Guide;

/**
 * Makes Claude Code aware of this tool the way proj and jacli are: a memory file in Claude Code's config folder and
 * one import line in its CLAUDE.md. Without it a session never learns the tool exists, so it is part of install.
 */
public final class ClaudeCode {

    private ClaudeCode() { }

    static final String FILE = "javabuildhelper.md";
    static final String IMPORT = "@" + FILE;
    static final String MARKER = "# javabuildhelper:";

    /** Claude Code's config folder: CLAUDE_CONFIG_DIR when set, else ~/.claude. */
    public static Path configDir() {
        var env = System.getenv("CLAUDE_CONFIG_DIR");
        return env != null && !env.isBlank() ? Path.of(env) : Path.of(System.getProperty("user.home"), ".claude");
    }

    /** Writes (or refreshes) the memory file and adds the import; returns what it did, one line per change. */
    public static String wire(Path dir) throws IOException {
        Files.createDirectories(dir);
        var file = dir.resolve(FILE);
        var text = Guide.resource("claude-code-memory.md");
        var out = new StringBuilder();
        if (Files.isRegularFile(file) && !Files.readString(file, UTF_8).startsWith(MARKER))
            return "left " + file + " alone: it exists and was not written by javabuildhelper";
        if (!Files.isRegularFile(file) || !Files.readString(file, UTF_8).equals(text)) {
            Files.writeString(file, text, UTF_8);
            out.append("wrote ").append(file).append('\n');
        }
        var claudeMd = dir.resolve("CLAUDE.md");
        var lines = Files.isRegularFile(claudeMd) ? new ArrayList<>(Files.readAllLines(claudeMd, UTF_8)) : new ArrayList<String>();
        if (lines.stream().noneMatch(l -> l.strip().equals(IMPORT))) {
            lines.add(IMPORT);
            Files.write(claudeMd, lines, UTF_8);
            out.append("added ").append(IMPORT).append(" to ").append(claudeMd).append('\n');
        }
        return out.isEmpty() ? "Claude Code already knows javabuildhelper (" + dir + ")" : out.toString().strip();
    }

    /** Removes the import line and the memory file (only if javabuildhelper wrote it). */
    public static String unwire(Path dir) throws IOException {
        var out = new StringBuilder();
        var claudeMd = dir.resolve("CLAUDE.md");
        if (Files.isRegularFile(claudeMd)) {
            var lines = new ArrayList<>(Files.readAllLines(claudeMd, UTF_8));
            if (lines.removeIf(l -> l.strip().equals(IMPORT))) {
                Files.write(claudeMd, lines, UTF_8);
                out.append("removed ").append(IMPORT).append(" from ").append(claudeMd).append('\n');
            }
        }
        var file = dir.resolve(FILE);
        if (Files.isRegularFile(file) && Files.readString(file, UTF_8).startsWith(MARKER)) {
            Files.delete(file);
            out.append("removed ").append(file).append('\n');
        }
        return out.isEmpty() ? "Claude Code had nothing of javabuildhelper (" + dir + ")" : out.toString().strip();
    }
}
