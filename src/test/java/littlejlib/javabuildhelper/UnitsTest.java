package littlejlib.javabuildhelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import littlejlib.javabuildhelper.env.Graal;
import org.junit.jupiter.api.Test;

/** The small pieces every command stands on. */
class UnitsTest {

    @Test
    void jsonRoundTrip() {
        var fields = new LinkedHashMap<String, Object>();
        fields.put("text", "a \"quoted\" C:\\path\nnext line");
        fields.put("n", 42);
        fields.put("ok", true);
        var json = Json.object(fields);
        assertEquals("a \"quoted\" C:\\path\nnext line", Json.field(json, "text"));
        assertEquals("42", Json.field(json, "n"));
        assertEquals("true", Json.field(json, "ok"));
    }

    @Test
    void aWindowsPathSurvivesTheJournal() {
        var path = "C:\\work\\target\\new\\run.exe --version";
        var json = Json.object(java.util.Map.of("text", path));
        assertEquals(path, Json.field(json, "text"), "a \\t or \\n inside a path must not become a tab or a newline");
    }

    @Test
    void settingsQuotedValues() {
        assertEquals(List.of("a", "b c"), Settings.quoted(" ['a', \"b c\"]   # a comment 'x'"));
        assertEquals(List.of("C:\\tools\\env.bat"), Settings.quoted(" 'C:\\tools\\env.bat'"));
        assertEquals(List.of(), Settings.quoted(" # only a comment"));
    }

    @Test
    void graalVersions() {
        assertFalse(new Graal(java.nio.file.Path.of("x"), "25.0.4", "Oracle").wanted(), "the 25.0 LTS line is never picked");
        assertFalse(new Graal(java.nio.file.Path.of("x"), "25.0.1", "GraalVM Community").wanted());
        assertTrue(new Graal(java.nio.file.Path.of("x"), "25.4.4.1.1", "Oracle").wanted());
        assertTrue(new Graal(java.nio.file.Path.of("x"), "25.6.5.1", "Oracle").wanted());
        assertTrue(new Graal(java.nio.file.Path.of("x"), "26.0.0", "Oracle").wanted());
    }

    @Test
    void everyTopicIsInTheBuildAndPlainAscii() {
        for (var name : List.of("index")) assertNotNull(Guide.text(name));
        for (var t : Topic.values()) {
            var text = Guide.text(t.file());
            assertTrue(text.length() > 200, t + " is too short");
            assertTrue(text.chars().allMatch(c -> c < 128), t + " has a non-ASCII character (Windows consoles garble them)");
        }
        assertEquals(Topic.PRIVATE_REPOS, Topic.of("private_repos"));
        assertEquals(Topic.PRIVATE_REPOS, Topic.of(" Private-Repos "));
    }
}
