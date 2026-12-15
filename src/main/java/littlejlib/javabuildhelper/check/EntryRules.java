package littlejlib.javabuildhelper.check;

import static littlejlib.javabuildhelper.check.Finding.info;
import static littlejlib.javabuildhelper.check.Finding.rule;
import static littlejlib.javabuildhelper.check.Finding.warn;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The jr_main entry class against the canonical one (guide entry). Nine drifted copies are why this exists. */
final class EntryRules {

    private EntryRules() { }

    static List<Finding> check(Path project, boolean sharedLibrary) {
        var out = new ArrayList<Finding>();
        var sources = new ArrayList<Path>(Sources.under(project, "src/native/java").files());
        sources.addAll(Sources.under(project, "src/main/java").files());
        var entry = sources.stream().filter(f -> Sources.text(f).contains("\"jr_main\"")).findFirst().orElse(null);
        if (entry == null) {
            if (sharedLibrary) out.add(rule("the shared library has no jr_main entry: a jr launcher cannot run it", "entry"));
            return out;
        }
        var where = project.relativize(entry).toString();
        var text = Sources.text(entry);
        if (!text.contains("\"jr_set_property\""))
            out.add(warn(where + ": no jr_set_property, so jr-apputils (install, update) sees none of jr's properties", "entry"));
        if (!text.contains("\"jr_set_exit_callback\""))
            out.add(warn(where + ": no jr_set_exit_callback, so jr cannot log an exit through System.exit", "entry"));
        if (!text.contains("isDaemon"))
            out.add(warn(where + ": does not wait for non-daemon threads before returning", "entry"));
        if (!text.contains("flush()"))
            out.add(warn(where + ": does not flush stdout and stderr before returning", "entry"));
        if (!text.contains("\"jr.hosted\""))
            out.add(warn(where + ": does not set the jr.hosted property, so the app cannot tell a jr-hosted library from a standalone image", "entry"));
        if (text.contains(".main(args)"))
            out.add(info(where + ": calls main, so the exit code comes from System.exit (accepted for an existing app; new code returns run(args))", "entry"));
        else if (!text.contains("return code"))
            out.add(warn(where + ": jr_main may not return the app's exit code", "entry"));
        return out;
    }
}
