package littlejlib.javabuildhelper.env;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import littlejlib.javabuildhelper.Os;
import littlejlib.javabuildhelper.Settings;
import littlejlib.javabuildhelper.journal.Journal;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

@Command(name = "build", mixinStandardHelpOptions = true,
        description = "Build the project's GraalVM library: its native profile, with GraalVM (25.4 or newer) and the C toolchain set for this one process, one build at a time; then copy it to build/native/ for the jrnative profile. Every build is journaled.")
public class BuildCmd implements Callable<Integer> {

    @Parameters(arity = "0..1", paramLabel = "<dir>", description = "The project folder (default: the current folder).")
    Path dir;

    @Option(names = "--quick", description = "-Ob: about half the build time, for iterating. Without it -O2, for what you measure or ship.")
    boolean quick;

    @Option(names = "--force", description = "Build even when free RAM is low.")
    boolean force;

    @Override
    public Integer call() throws Exception {
        var project = (dir == null ? Path.of("") : dir).toAbsolutePath().normalize();
        var pom = project.resolve("pom.xml");
        if (!Files.isRegularFile(pom)) return fail("no pom.xml in " + project + " (a multi-module project: pass the module folder)", 2);
        var image = imageName(Files.readString(pom, UTF_8));
        if (image == null) return fail("no native profile with an <imageName> in " + pom + " (guide pom)", 2);
        var settings = Settings.load();
        var graal = Graal.pick(settings, Graal.all(settings));
        var cc = Toolchain.found(settings);
        if (graal == null || cc == null) return fail("the toolchain is incomplete here: run javabuildhelper env, or build the library on a GitHub runner (javabuildhelper guide ci, \"When this machine cannot build\")", 1);
        var free = Memory.freeMb();
        if (free >= 0 && free < Memory.LOW_MB && !force)
            return fail(free + " MB of RAM free: a native build would make this machine swap. Build the library on a GitHub runner instead (javabuildhelper guide ci, \"When this machine cannot build\": one workflow, three commands), or free memory, or pass --force. Do not just wait.", 1);
        var lockFile = Settings.file().resolveSibling("build.lock");
        Files.createDirectories(lockFile.getParent());
        try (var channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var lock = channel.tryLock()) {
            if (lock == null) return fail("another native build is running (" + lockFile + "): one at a time", 1);
            return run(project, image, graal, free);
        }
    }

    int run(Path project, String image, Graal graal, long freeMb) throws Exception {
        System.out.println("building " + image + " with GraalVM " + graal.version() + (quick ? " (-Ob)" : " (-O2)") + " in " + project);
        var started = System.nanoTime();
        var code = Os.windows() ? windows(project, graal) : unix(project, graal);
        var took = Duration.ofNanos(System.nanoTime() - started);
        var built = project.resolve("target/" + image + library());
        var ok = code == 0 && Files.isRegularFile(built);
        var mb = ok ? Files.size(built) / (1024 * 1024) : -1;
        Journal.record("build", (ok ? "built " : "FAILED ") + image + " in " + minutes(took) + (ok ? ", " + mb + " MB" : ", exit " + code),
                Map.of("project", project.toString(), "image", image, "graalvm", graal.version(), "quick", quick,
                        "exit", code, "seconds", took.toSeconds(), "mb", mb, "freeMb", freeMb));
        if (code != 0) return fail("the native build failed (exit " + code + ") after " + minutes(took), code);
        if (!ok) return fail("the build ended without " + built, 1);
        var dest = project.resolve("build/native/" + image + library());
        Files.createDirectories(dest.getParent());
        Files.copy(built, dest, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("built " + project.relativize(dest) + " (" + mb + " MB) in " + minutes(took) + (Os.windows()
                ? ". Next: mvn -Djrexe -Djrnative -Djr.nativeVerify=none package, then guide test."
                : ". jr runs native libraries on Windows only so far; here jr runs the jar, and this build proves the profile."));
        return 0;
    }

    String mavenArgs() {
        return "-B -ntp -Pnative -DskipTests -Dnative.optimization=" + (quick ? "b" : "2") + " package";
    }

    /** Windows: the MSVC script must run in the same cmd process as Maven, so one temporary script does both. */
    int windows(Path project, Graal graal) throws Exception {
        var script = Files.createTempFile("javabuildhelper-build", ".cmd");
        try {
            Files.write(script, List.of(
                    "@echo off",
                    "call \"" + Msvc.script(Settings.load()) + "\" >nul",
                    "set \"GRAALVM_HOME=" + graal.home() + "\"",
                    "set \"JAVA_HOME=" + graal.home() + "\"",
                    "set \"PATH=" + graal.home() + "\\bin;%PATH%\"",
                    "cd /d \"" + project + "\" || exit /b 1",
                    "call mvn.cmd " + mavenArgs()), UTF_8);
            return new ProcessBuilder("cmd.exe", "/c", script.toString()).inheritIO().start().waitFor();
        } finally {
            Files.deleteIfExists(script);
        }
    }

    /** Linux and macOS: the C toolchain is already on PATH; GraalVM goes into this process's environment only. */
    int unix(Path project, Graal graal) throws Exception {
        var command = new java.util.ArrayList<String>(List.of("mvn"));
        command.addAll(List.of(mavenArgs().split(" ")));
        var pb = new ProcessBuilder(command).directory(project.toFile()).inheritIO();
        var env = pb.environment();
        env.put("GRAALVM_HOME", graal.home().toString());
        env.put("JAVA_HOME", graal.home().toString());
        env.put("PATH", graal.home().resolve("bin") + java.io.File.pathSeparator + env.getOrDefault("PATH", ""));
        return pb.start().waitFor();
    }

    static String library() {
        return Os.windows() ? ".dll" : Os.mac() ? ".dylib" : ".so";
    }

    static String imageName(String pom) {
        var at = pom.indexOf("<id>native</id>");
        if (at < 0) return null;
        var m = java.util.regex.Pattern.compile("<imageName>([^<]+)</imageName>").matcher(pom);
        return m.find(at) ? m.group(1).strip() : null;
    }

    static String minutes(Duration d) {
        return d.toMinutes() + "m" + String.format("%02d", d.toSecondsPart()) + "s";
    }

    static int fail(String message, int code) {
        System.err.println(message);
        return code;
    }
}
