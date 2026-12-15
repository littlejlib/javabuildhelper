package littlejlib.javabuildhelper.env;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;
import littlejlib.javabuildhelper.Settings;

/**
 * A GraalVM install, known by what its `release` file says (GRAALVM_VERSION), never by its folder name: a folder
 * called graalvm-25 is the 25.0 LTS line, and a global GRAALVM_HOME often points at an older one (guide env).
 */
public record Graal(Path home, String version, String implementor) {

    /** The oldest line this guide verified (25.4); newer ones are taken too, the newest first. */
    public static final String WANTED = "25.4";

    public boolean wanted() {
        var v = numbers(version);
        return v[0] > 25 || v[0] == 25 && v[1] >= 4;
    }

    static int[] numbers(String version) {
        var parts = version.split("[^0-9]+");
        var out = new int[6];
        for (var i = 0; i < Math.min(parts.length, out.length); i++)
            out[i] = parts[i].isEmpty() ? 0 : Integer.parseInt(parts[i]);
        return out;
    }

    static final Comparator<Graal> NEWEST_FIRST = (a, b) -> java.util.Arrays.compare(numbers(b.version), numbers(a.version));

    public static Graal at(Path home) {
        var release = home.resolve("release");
        if (!Files.isRegularFile(release) || !Files.isRegularFile(home.resolve("bin/native-image.cmd"))
                && !Files.isRegularFile(home.resolve("bin/native-image"))) return null;
        try {
            var text = Files.readString(release, UTF_8);
            var version = field(text, "GRAALVM_VERSION");
            return version == null ? null : new Graal(home.toAbsolutePath().normalize(), version, field(text, "IMPLEMENTOR"));
        } catch (IOException e) {
            return null;
        }
    }

    static String field(String release, String key) {
        var m = Pattern.compile(key + "=\"([^\"]*)\"").matcher(release);
        return m.find() ? m.group(1) : null;
    }

    /** Every GraalVM found: graalvm.home in the settings, GRAALVM_HOME, JAVA_HOME, their siblings, the usual places of each OS. */
    public static List<Graal> all(Settings settings) {
        var places = new LinkedHashSet<Path>();
        settings.list("graalvm.home").forEach(p -> places.add(Path.of(p)));
        for (var env : List.of("GRAALVM_HOME", "JAVA_HOME")) {
            var v = System.getenv(env);
            if (v == null || v.isBlank()) continue;
            var p = Path.of(v);
            places.add(p);
            if (p.getParent() != null) siblings(p.getParent(), places);
        }
        var home = System.getProperty("user.home");
        for (var parent : List.of(home + "/.jdks", home + "/.sdkman/candidates/java", "C:/Program Files/Java", "C:/Program Files/GraalVM",
                "/usr/lib/jvm", "/opt", home + "/opt", "/Library/Java/JavaVirtualMachines", home + "/Library/Java/JavaVirtualMachines"))
            siblings(Path.of(parent), places);
        var out = new ArrayList<Graal>();
        for (var p : places) {
            var direct = at(p);
            var g = direct != null ? direct : at(p.resolve("Contents/Home"));   // a macOS .jdk bundle
            if (g != null && out.stream().noneMatch(o -> o.home().equals(g.home()))) out.add(g);
        }
        out.sort(NEWEST_FIRST);
        return out;
    }

    static void siblings(Path parent, LinkedHashSet<Path> into) {
        if (!Files.isDirectory(parent)) return;
        try (var list = Files.list(parent)) {
            list.filter(Files::isDirectory).forEach(into::add);
        } catch (IOException ignored) {
            // an unreadable folder holds no install we can use
        }
    }

    /** The one to build with: graalvm.home from the settings if it is 25.4 or newer, else the newest such install, else null. */
    public static Graal pick(Settings settings, List<Graal> all) {
        var configured = settings.list("graalvm.home");
        if (!configured.isEmpty()) {
            var p = Path.of(configured.getFirst());
            var g = at(p) != null ? at(p) : at(p.resolve("Contents/Home"));
            if (g != null && g.wanted()) return g;
        }
        return all.stream().filter(Graal::wanted).findFirst().orElse(null);
    }
}
