package littlejlib.javabuildhelper.self;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import jarrunner.jr.apputils.JrApp;

/** macOS and Linux: a command-line tool is copied into ~/.local/bin; jr's own install would turn it into an .app. */
final class Posix {

    private Posix() { }

    static Path command() {
        return Path.of(System.getProperty("user.home"), ".local", "bin", "javabuildhelper");
    }

    static int install() {
        var exe = JrApp.exe();
        if (exe.isEmpty()) {
            System.err.println("install runs from the javabuildhelper binary, not from a jar: https://github.com/littlejlib/javabuildhelper/releases/latest");
            return 1;
        }
        try {
            var target = command();
            Files.createDirectories(target.getParent());
            if (!Files.exists(target) || !Files.isSameFile(exe.get(), target))
                Files.copy(exe.get(), target, StandardCopyOption.REPLACE_EXISTING);
            Files.setPosixFilePermissions(target, PosixFilePermissions.fromString("rwxr-xr-x"));
            System.out.println("javabuildhelper is installed as " + target + ". Make sure " + target.getParent() + " is on your PATH.");
            return 0;
        } catch (IOException e) {
            System.err.println("javabuildhelper: " + e);
            return 1;
        }
    }

    static int uninstall() {
        try {
            System.out.println(Files.deleteIfExists(command()) ? "removed " + command() : "nothing to remove at " + command());
            return 0;
        } catch (IOException e) {
            System.err.println("javabuildhelper: " + e);
            return 1;
        }
    }
}
