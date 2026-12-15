package littlejlib.javabuildhelper.env;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import littlejlib.javabuildhelper.Os;
import littlejlib.javabuildhelper.Settings;

/**
 * Windows only: the script that sets INCLUDE, LIB and the MSVC PATH for one process: the settings' msvc.env, else a
 * standard Visual Studio or Build Tools install found through vswhere (its vcvars64.bat), else null.
 */
public final class Msvc {

    private Msvc() { }

    public static Path script(Settings settings) {
        if (!Os.windows()) return null;
        var configured = settings.list("msvc.env");
        if (!configured.isEmpty()) {
            var p = Path.of(configured.getFirst());
            return Files.isRegularFile(p) ? p : null;
        }
        var vswhere = Path.of("C:/Program Files (x86)/Microsoft Visual Studio/Installer/vswhere.exe");
        if (!Files.isRegularFile(vswhere)) return null;
        try {
            var p = new ProcessBuilder(vswhere.toString(), "-latest", "-products", "*", "-requires",
                    "Microsoft.VisualStudio.Component.VC.Tools.x86.x64", "-property", "installationPath")
                    .redirectErrorStream(true).start();
            var out = new String(p.getInputStream().readAllBytes()).strip();
            p.waitFor();
            if (out.isEmpty()) return null;
            var vcvars = Path.of(out.lines().findFirst().orElse(""), "VC/Auxiliary/Build/vcvars64.bat");
            return Files.isRegularFile(vcvars) ? vcvars : null;
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }
}
