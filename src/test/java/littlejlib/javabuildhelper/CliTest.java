package littlejlib.javabuildhelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import littlejlib.javabuildhelper.journal.Journal;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The verbs end to end, with exit codes, against a scratch home so the real journal and settings are never touched. */
class CliTest {

    static String realHome;
    static Path home;

    @BeforeAll
    static void scratchHome() throws Exception {
        realHome = System.getProperty("user.home");
        home = Files.createTempDirectory("jbh-home");
        System.setProperty("user.home", home.toString());
    }

    @AfterAll
    static void restoreHome() {
        System.setProperty("user.home", realHome);
    }

    @Test
    void exitCodes() {
        assertEquals(0, Main.run(new String[] {}));
        assertEquals(0, Main.run(new String[] {"--version"}));
        assertEquals(0, Main.run(new String[] {"guide", "traps"}));
        assertEquals(2, Main.run(new String[] {"guide", "nosuch"}));
        assertEquals(1, Main.run(new String[] {"check", "src/test/resources/fixtures/standalone"}));
        assertEquals(0, Main.run(new String[] {"check", "src/test/resources/fixtures/convention"}));
        assertEquals(2, Main.run(new String[] {"check", "src/test/resources/fixtures/does-not-exist"}));
        assertEquals(2, Main.run(new String[] {"learned"}));
        assertEquals(0, Main.run(new String[] {"check", "src/test/resources/fixtures/managed"}), "a multi-module root is checked module by module, without false rules");
    }

    @Test
    void theJournalRecordsAndReviews() {
        assertEquals(0, Main.run(new String[] {"learned", "a test learning: nothing to fix"}));
        var learned = Journal.unreviewed();
        assertEquals(1, learned.size());
        var id = Json.field(learned.getFirst(), "id");
        assertEquals(0, Main.run(new String[] {"learned", "--reviewed", id, "moved into guide traps"}));
        assertEquals(0, Journal.unreviewed().size());
        assertTrue(Journal.file().startsWith(home), "the journal lives under the (scratch) home");
        assertEquals(0, Main.run(new String[] {"journal", "--last", "5"}));
    }

    @Test
    void measureAgainstTheFloorOfThisOs() {
        var floor = Os.windows() ? new String[] {"measure", "--runs", "2", "cmd.exe", "/c", "exit", "0"} : new String[] {"measure", "--runs", "2", "true"};
        assertEquals(0, Main.run(floor));
        assertTrue(Journal.lines().stream().anyMatch(l -> "measure".equals(Json.field(l, "kind"))));
    }

    @Test
    void envRunsOnEveryOs() {
        var code = Main.run(new String[] {"env"});
        assertTrue(code == 0 || code == 1, "env answers 0 (ready) or 1 (something missing), never crashes: " + code);
    }
}
