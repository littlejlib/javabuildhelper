package littlejlib.javabuildhelper.check;

import static java.util.stream.Collectors.joining;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

@Command(name = "check", mixinStandardHelpOptions = true,
        description = "Check a project (the folder holding its pom.xml) against the convention: the native, jrexe and jrnative profiles, the jr_main entry, app code that assumes a standalone exe, and the built library. On a multi-module project's root it checks every module. Exit 1 when a RULE is broken.")
public class CheckCmd implements Callable<Integer> {

    @Parameters(arity = "0..1", paramLabel = "<dir>", description = "The project folder (default: the current folder).")
    Path dir;

    @Option(names = "--json", description = "Findings as JSON.")
    boolean json;

    @Override
    public Integer call() throws Exception {
        var project = (dir == null ? Path.of("") : dir).toAbsolutePath().normalize();
        var pomFile = project.resolve("pom.xml");
        if (!Files.isRegularFile(pomFile)) {
            System.err.println("no pom.xml in " + project);
            return 2;
        }
        var pom = Pom.read(pomFile);
        var modules = pom.modules();
        if (modules.isEmpty() || pom.profile("native") != null) return report(List.of(pomFile), List.of(findings(project, pom)));
        // A multi-module root holds plugin defaults (pluginManagement), not an app: judging it as one gave false rules.
        var poms = new ArrayList<Path>();
        var results = new ArrayList<List<Finding>>();
        for (var m : modules) {
            var moduleDir = project.resolve(m).normalize();
            var modulePom = moduleDir.resolve("pom.xml");
            if (!Files.isRegularFile(modulePom)) continue;
            poms.add(modulePom);
            results.add(findings(moduleDir, Pom.read(modulePom)));
        }
        if (!json) System.out.println("a multi-module project (" + pomFile + "): checking each module");
        return report(poms, results);
    }

    /** Every rule for one project or module. */
    static List<Finding> findings(Path project, Pom pom) {
        var findings = new ArrayList<Finding>(PomRules.check(pom));
        var nativeProfile = pom.profile("native");
        if (nativeProfile != null) {
            var nmp = Pom.plugin(nativeProfile, "native-maven-plugin");
            findings.addAll(EntryRules.check(project, nmp != null && nmp.contains("<sharedLibrary>true</sharedLibrary>")));
            findings.addAll(CodeRules.check(project));
            findings.addAll(LibraryRules.check(project, pom));
        }
        var rules = findings.stream().filter(f -> f.level() == Level.RULE).count();
        var warns = findings.stream().filter(f -> f.level() == Level.WARN).count();
        littlejlib.javabuildhelper.journal.Journal.record("check", project.getFileName() + ": " + rules + " rule(s), " + warns + " warning(s)",
                java.util.Map.of("project", project.toString(), "rules", rules, "warnings", warns));
        return findings;
    }

    int report(List<Path> poms, List<List<Finding>> results) {
        if (json) {
            var parts = new ArrayList<String>();
            for (var i = 0; i < poms.size(); i++) parts.add(Report.json(poms.get(i), results.get(i)));
            System.out.println(parts.size() == 1 ? parts.getFirst() : parts.stream().collect(joining(",", "[", "]")));
        } else {
            for (var i = 0; i < poms.size(); i++) Report.text(poms.get(i), results.get(i));
        }
        return results.stream().flatMap(List::stream).anyMatch(f -> f.level() == Level.RULE) ? 1 : 0;
    }
}
