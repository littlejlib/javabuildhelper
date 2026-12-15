package littlejlib.javabuildhelper;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.io.UncheckedIOException;

/** The guide text, carried inside the tool so it always describes the version that prints it. */
public final class Guide {

    private Guide() { }

    static final String ROOT = "/littlejlib/javabuildhelper/guide/";

    static String text(String name) {
        return read(ROOT + name + ".md");
    }

    /** Another text resource of this tool, by file name (littlejlib/javabuildhelper/<name>). */
    public static String resource(String name) {
        return read("/littlejlib/javabuildhelper/" + name);
    }

    static String read(String path) {
        try (var in = Guide.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("the resource '" + path + "' is missing from this build");
            return new String(in.readAllBytes(), UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
