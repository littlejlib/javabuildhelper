package littlejlib.javabuildhelper.check;

import static littlejlib.javabuildhelper.check.Finding.info;
import static littlejlib.javabuildhelper.check.Finding.rule;
import static littlejlib.javabuildhelper.check.Finding.warn;

import java.util.ArrayList;
import java.util.List;

/** The native, jrexe and jrnative profiles against guide pom. Every rule here comes from a case that happened. */
final class PomRules {

    private PomRules() { }

    static List<Finding> check(Pom pom) {
        var out = new ArrayList<Finding>();
        var modules = pom.modules();
        if (!modules.isEmpty() && pom.profile("native") == null)
            out.add(info("a multi-module project: its apps live in modules; run check on each (" + String.join(", ", modules) + ")", "pom"));
        var jr = Pom.plugin(pom.text(), "jr-maven-plugin");
        if (jr == null) out.add(info("no jr-maven-plugin: this app is not a jr app yet", "jrapps"));
        else jrRules(pom, jr, out);
        var nativeProfile = pom.profile("native");
        if (nativeProfile == null) {
            out.add(info("no native profile: the app runs as a jar (whether a library is worth it: guide decide)", "decide"));
            return out;
        }
        nativeRules(pom, nativeProfile, out);
        if (jr != null && !pom.text().contains("<nativeLibraries>"))
            out.add(rule("a native profile exists but no launcher carries the library: add the jrnative profile", "pom"));
        return out;
    }

    static void jrRules(Pom pom, String jr, List<Finding> out) {
        // A module often takes the plugin's configuration and version from its parent's pluginManagement.
        if (!pom.text().contains("<jvmMode>dll</jvmMode>") && !pom.parentText().contains("<jvmMode>dll</jvmMode>"))
            out.add(rule("jvmMode dll is missing: on Windows the app runs as a child java.exe, not under its own name", "jrapps"));
        var version = pom.value(jr, "version");
        if (version == null) version = pom.value(Pom.plugin(pom.parentText(), "jr-maven-plugin"), "version");
        if (Pom.unresolved(version))
            out.add(info("jr-maven-plugin " + version + ": the version comes from a property this check could not resolve; make sure it is 1.9.0 or later", "jrapps"));
        else if (!Pom.atLeast(version, 1, 9))
            out.add(warn("jr-maven-plugin " + version + ": pin 1.9.0 or later when this app next changes (older ones make a macOS app that fails codesign)", "jrapps"));
    }

    static void nativeRules(Pom pom, String profile, List<Finding> out) {
        var nmp = Pom.plugin(profile, "native-maven-plugin");
        if (nmp == null) {
            out.add(warn("the native profile has no native-maven-plugin", "pom"));
            return;
        }
        if (!nmp.contains("<sharedLibrary>true</sharedLibrary>") || nmp.contains("<mainClass>"))
            out.add(rule("the native profile builds a STANDALONE exe (<mainClass>, no <sharedLibrary>true): build a shared library that a jr launcher runs", "convert"));
        if (!profile.contains("<finalName>") && !separateShadeJar(pom))
            out.add(rule("the native profile has no output name of its own: its thin jar overwrites the full jar a running launcher uses", "traps"));
        if (!nmp.contains("--exact-reachability-metadata"))
            out.add(rule("--exact-reachability-metadata is missing: a lookup without metadata then fails silently instead of naming the entry", "metadata"));
        if (!nmp.contains("-R:MaxHeapSize"))
            out.add(warn("no -R:MaxHeapSize: runtime -Xmx does not reach a library, so the heap is uncapped", "pom"));
        if (nmp.contains("<fallback>"))
            out.add(warn("<fallback> is obsolete since GraalVM 25.1: remove it", "traps"));
        if (nmp.contains("<metadataRepository><enabled>true</enabled>"))
            out.add(warn("the community metadata repository is enabled: fine for third-party reflective libraries, say which in the pom", "metadata"));
    }

    /** The other accepted way: the shaded jar goes to its own folder and the launcher runs that one. */
    static boolean separateShadeJar(Pom pom) {
        var shade = Pom.plugin(pom.text(), "maven-shade-plugin");
        var outputFile = pom.value(shade, "outputFile");
        var jar = pom.value(Pom.plugin(pom.text(), "jr-maven-plugin"), "jar");
        return outputFile != null && jar != null && outputFile.equals(jar);
    }
}
