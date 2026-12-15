package littlejlib.javabuildhelper;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ~/littlejlib/javabuildhelper/settings.toml: the machine's own facts (folders, private notes), never in the public
 * guide. Read line by line: `key = 'value'` or `key = ['a', 'b']`; every quoted string on the line is a value, taken
 * literally (no escapes, so single quotes suit Windows paths); `#` outside quotes starts a comment.
 */
public record Settings(Map<String, List<String>> values) {

    public static Path file() {
        return Path.of(System.getProperty("user.home"), "littlejlib", "javabuildhelper", "settings.toml");
    }

    public static Settings load() {
        var f = file();
        if (!Files.isRegularFile(f)) return new Settings(Map.of());
        try {
            var map = new LinkedHashMap<String, List<String>>();
            for (var line : Files.readAllLines(f, UTF_8)) {
                var eq = line.indexOf('=');
                if (eq < 0 || line.strip().startsWith("#")) continue;
                map.put(line.substring(0, eq).strip(), quoted(line.substring(eq + 1)));
            }
            return new Settings(map);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<String> quoted(String rhs) {
        var out = new ArrayList<String>();
        var quote = (char) 0;
        var start = 0;
        for (var i = 0; i < rhs.length(); i++) {
            var c = rhs.charAt(i);
            if (quote == 0 && c == '#') break;
            if (quote == 0 && (c == '\'' || c == '"')) { quote = c; start = i + 1; }
            else if (c == quote) { out.add(rhs.substring(start, i)); quote = 0; }
        }
        return out;
    }

    public List<String> list(String key) {
        return values.getOrDefault(key, List.of());
    }
}
