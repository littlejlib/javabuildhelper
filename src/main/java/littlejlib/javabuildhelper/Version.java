package littlejlib.javabuildhelper;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import picocli.CommandLine.IVersionProvider;

/** The version Maven filtered into version.txt. */
public final class Version implements IVersionProvider {

    @Override
    public String[] getVersion() {
        return new String[] {"javabuildhelper " + version()};
    }

    static String version() {
        try (var in = Version.class.getResourceAsStream("/littlejlib/javabuildhelper/version.txt")) {
            return in == null ? "unknown" : new String(in.readAllBytes(), UTF_8).strip();
        } catch (IOException e) {
            return "unknown";
        }
    }
}
