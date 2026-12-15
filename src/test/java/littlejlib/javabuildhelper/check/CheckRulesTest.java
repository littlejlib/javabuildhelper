package littlejlib.javabuildhelper.check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** check against two fixtures: one shaped like a profile that broke a live tool, one that follows guide pom. */
class CheckRulesTest {

    static final Path STANDALONE = Path.of("src/test/resources/fixtures/standalone");
    static final Path CONVENTION = Path.of("src/test/resources/fixtures/convention");

    static List<Finding> all(Path project) throws Exception {
        var pom = Pom.read(project.resolve("pom.xml"));
        var out = new java.util.ArrayList<>(PomRules.check(pom));
        out.addAll(EntryRules.check(project.toAbsolutePath(), true));
        out.addAll(CodeRules.check(project.toAbsolutePath()));
        return out;
    }

    static boolean has(List<Finding> findings, Level level, String words) {
        return findings.stream().anyMatch(f -> f.level() == level && f.what().contains(words));
    }

    @Test
    void theStandaloneShapeBreaksEveryRuleItBroke() throws Exception {
        var f = all(STANDALONE);
        assertTrue(has(f, Level.RULE, "STANDALONE"), "a standalone exe: " + f);
        assertTrue(has(f, Level.RULE, "no output name of its own"), "the thin jar overwriting the live one: " + f);
        assertTrue(has(f, Level.RULE, "--exact-reachability-metadata"), f.toString());
        assertTrue(has(f, Level.RULE, "jrnative"), f.toString());
        assertTrue(has(f, Level.RULE, "no jr_main"), f.toString());
        assertTrue(has(f, Level.WARN, "jr-maven-plugin 1.6.0"), f.toString());
        assertTrue(has(f, Level.WARN, "-Xmx768m"), "the daemon's runtime options: " + f);
    }

    @Test
    void theConventionPassesWithoutWarnings() throws Exception {
        var f = all(CONVENTION);
        assertEquals(0, f.stream().filter(x -> x.level() != Level.INFO).count(), f.toString());
    }

    @Test
    void aModuleTakesThePluginVersionFromItsParentAndTheAggregatorSaysSo() throws Exception {
        var module = PomRules.check(Pom.read(Path.of("src/test/resources/fixtures/multi/app/pom.xml")));
        assertTrue(module.stream().noneMatch(f -> f.what().contains("jr-maven-plugin")), "1.10.0 from the parent: " + module);
        var aggregator = PomRules.check(Pom.read(Path.of("src/test/resources/fixtures/multi/pom.xml")));
        assertTrue(has(aggregator, Level.INFO, "multi-module"), aggregator.toString());
    }

    @Test
    void aModuleWithItsPluginVersionInTheParentsPluginManagementIsJudgedRightly() throws Exception {
        var module = PomRules.check(Pom.read(Path.of("src/test/resources/fixtures/managed/app/pom.xml")));
        assertTrue(module.stream().noneMatch(f -> f.level() == Level.RULE), "jvmMode dll is set in the module: " + module);
        assertTrue(has(module, Level.WARN, "jr-maven-plugin 1.6.0"), "the version comes from the parent: " + module);
    }

    @Test
    void versionsCompareNumerically() {
        assertTrue(Pom.atLeast("1.10.0", 1, 9));
        assertTrue(Pom.atLeast("1.9.0", 1, 9));
        assertTrue(!Pom.atLeast("1.8.0", 1, 9));
        assertTrue(!Pom.atLeast(null, 1, 9));
    }
}
