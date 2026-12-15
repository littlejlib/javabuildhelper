package littlejlib.javabuildhelper.check;

import static littlejlib.javabuildhelper.check.Finding.info;
import static littlejlib.javabuildhelper.check.Finding.warn;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** The built library where the jrnative profile picks it up. Its exports are checked by jr-maven-plugin when it bakes. */
final class LibraryRules {

    private LibraryRules() { }

    static List<Finding> check(Path project, Pom pom) {
        var name = pom.value(Pom.plugin(pom.profile("native"), "native-maven-plugin"), "imageName");
        if (name == null) return List.of();
        var dll = project.resolve("build/native/" + name + ".dll");
        if (!Files.isRegularFile(dll)) return List.of(info("no library built yet at " + project.relativize(dll), "convert"));
        var mb = dll.toFile().length() / (1024 * 1024);
        if (dll.toFile().lastModified() < Sources.newest(project))
            return List.of(warn(project.relativize(dll) + " (" + mb + " MB) is older than the newest source: rebuild before you test or ship", "convert"));
        return List.of(info(project.relativize(dll) + ": " + mb + " MB, newer than every source", "measure"));
    }
}
