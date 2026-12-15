package littlejlib.javabuildhelper.check;

import static littlejlib.javabuildhelper.check.Finding.info;
import static littlejlib.javabuildhelper.check.Finding.warn;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * App code written for a standalone native exe: it starts itself with runtime options, which a jr-hosted library
 * receives as plain arguments. A finding is a place to look, not proof; a file that already asks hostedByJr (or reads
 * the jr.hosted property) is reported as guarded, so a fixed app does not keep warning.
 */
final class CodeRules {

    private CodeRules() { }

    static final Pattern RUNTIME_OPTION = Pattern.compile("\"-(Xm[sxn]\\d|Duser\\.home=)");
    static final int MAX = 5;

    static List<Finding> check(Path project) {
        var out = new ArrayList<Finding>();
        for (var f : Sources.under(project, "src/main/java").files()) {
            var text = Sources.text(f);
            var guarded = text.contains("hostedByJr") || text.contains("jr.hosted");
            var lines = text.split("\n");
            for (var i = 0; i < lines.length && out.size() < MAX; i++) {
                if (!RUNTIME_OPTION.matcher(lines[i]).find()) continue;
                var where = project.relativize(f) + ":" + (i + 1) + ": " + lines[i].strip();
                out.add(guarded
                        ? info(where + "  (a runtime option in a file that checks hostedByJr: make sure this path is not taken inside a jr-hosted library)", "entry")
                        : warn(where + "  (a runtime option: inside a jr-hosted library it reaches main as an argument)", "entry"));
            }
        }
        return out;
    }
}
