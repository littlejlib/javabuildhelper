package littlejlib.javabuildhelper;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.io.UncheckedIOException;

/** The guide text, carried inside the tool so it always describes the version that prints it. */
final class Guide {

    private Guide() { }

    static final String ROOT = "/littlejlib/javabuildhelper/guide/";

    static String text(String name) {
        try (var in = Guide.class.getResourceAsStream(ROOT + name + ".md")) {
            if (in == null) throw new IllegalStateException("the guide resource '" + name + "' is missing from this build");
            return new String(in.readAllBytes(), UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
