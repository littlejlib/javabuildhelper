package littlejlib.javabuildhelper;

import static java.util.stream.Collectors.joining;

import java.util.Map;
import java.util.regex.Pattern;

/** The little JSON this tool writes and reads back (journal lines, check reports): strings, numbers, flat objects. */
public final class Json {

    private Json() { }

    public static String q(String s) {
        if (s == null) return "null";
        var out = new StringBuilder("\"");
        for (var c : s.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> out.append(c < 0x20 ? String.format("\\u%04x", (int) c) : String.valueOf(c));
            }
        }
        return out.append('"').toString();
    }

    /** A flat object; numbers and booleans as they are, everything else as a string. */
    public static String object(Map<String, ?> fields) {
        return fields.entrySet().stream().map(e -> q(e.getKey()) + ":" + value(e.getValue())).collect(joining(",", "{", "}"));
    }

    static String value(Object v) {
        return v instanceof Number || v instanceof Boolean ? String.valueOf(v) : q(v == null ? null : String.valueOf(v));
    }

    /** The string value of a key in one flat object this class wrote, or null. */
    public static String field(String json, String key) {
        var m = Pattern.compile("\"" + Pattern.quote(key) + "\":(\"((?:[^\"\\\\]|\\\\.)*)\"|[-0-9.a-z]+)").matcher(json);
        if (!m.find()) return null;
        return m.group(2) != null ? unescape(m.group(2)) : m.group(1);
    }

    static String unescape(String s) {
        return s.replace("\\n", "\n").replace("\\r", "\r").replace("\\t", "\t").replace("\\\"", "\"").replace("\\\\", "\\");
    }
}
