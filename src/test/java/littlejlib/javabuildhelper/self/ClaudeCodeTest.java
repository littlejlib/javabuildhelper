package littlejlib.javabuildhelper.self;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;

/** install makes Claude Code aware of the tool; uninstall takes only its own lines out again. */
class ClaudeCodeTest {

    @Test
    void wireIsIdempotentAndUnwireLeavesOtherLines() throws Exception {
        var dir = Files.createTempDirectory("claude-config");
        Files.write(dir.resolve("CLAUDE.md"), List.of("@other.md", "a line of the user's"), UTF_8);
        assertTrue(ClaudeCode.wire(dir).contains("added @javabuildhelper.md"));
        assertTrue(Files.readString(dir.resolve("javabuildhelper.md"), UTF_8).startsWith(ClaudeCode.MARKER));
        assertTrue(ClaudeCode.wire(dir).startsWith("Claude Code already knows"), "a second run changes nothing");
        assertEquals(1, Files.readAllLines(dir.resolve("CLAUDE.md"), UTF_8).stream().filter("@javabuildhelper.md"::equals).count());
        ClaudeCode.unwire(dir);
        assertEquals(List.of("@other.md", "a line of the user's"), Files.readAllLines(dir.resolve("CLAUDE.md"), UTF_8));
        assertFalse(Files.exists(dir.resolve("javabuildhelper.md")));
    }

    @Test
    void aFileItDidNotWriteIsLeftAlone() throws Exception {
        var dir = Files.createTempDirectory("claude-config");
        Files.writeString(dir.resolve("javabuildhelper.md"), "someone's own notes", UTF_8);
        assertTrue(ClaudeCode.wire(dir).startsWith("left "));
        assertEquals("someone's own notes", Files.readString(dir.resolve("javabuildhelper.md"), UTF_8));
        ClaudeCode.unwire(dir);
        assertTrue(Files.exists(dir.resolve("javabuildhelper.md")), "unwire never deletes a file it did not write");
    }

    @Test
    void aMissingClaudeMdIsCreated() throws Exception {
        var dir = Files.createTempDirectory("claude-config").resolve("fresh");
        ClaudeCode.wire(dir);
        assertEquals(List.of("@javabuildhelper.md"), Files.readAllLines(dir.resolve("CLAUDE.md"), UTF_8));
    }
}
