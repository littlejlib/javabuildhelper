package littlejlib.javabuildhelper.env;

import java.nio.file.Files;
import java.nio.file.Path;
import littlejlib.javabuildhelper.Os;
import littlejlib.javabuildhelper.Settings;

/**
 * The C toolchain native-image needs besides GraalVM: MSVC on Windows (a script that sets it up for one process),
 * gcc on Linux (with the zlib and glibc development packages), Xcode's command line tools on macOS.
 */
public final class Toolchain {

    private Toolchain() { }

    /** A one-line description of what was found, or null when it is missing. */
    public static String found(Settings settings) {
        if (Os.windows()) {
            var msvc = Msvc.script(settings);
            return msvc == null ? null : "MSVC environment script " + msvc;
        }
        var cc = onPath(Os.mac() ? "clang" : "gcc");
        return cc == null ? null : (Os.mac() ? "clang " : "gcc ") + cc;
    }

    public static String missing() {
        return Os.windows()
                ? "the MSVC environment script: set msvc.env in " + Settings.file() + " (a vcvars64.bat, or a script that sets INCLUDE, LIB and PATH)"
                : Os.mac() ? "clang: install Xcode's command line tools (xcode-select --install)"
                : "gcc: install gcc, zlib1g-dev and libc6-dev (Debian/Ubuntu: apt-get install -y build-essential zlib1g-dev)";
    }

    static Path onPath(String name) {
        var path = System.getenv("PATH");
        if (path == null) return null;
        for (var dir : path.split(java.io.File.pathSeparator)) {
            if (dir.isBlank()) continue;
            var p = Path.of(dir, name);
            if (Files.isExecutable(p)) return p;
        }
        return null;
    }
}
