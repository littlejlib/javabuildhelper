package littlejlib.javabuildhelper.check;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A pom read as text, comments removed, with its parent's text when it has a local parent (properties such as the
 * plugin version often live there). The checks look for the shapes our convention writes (guide pom), not for every
 * way Maven allows: a project that does it differently gets a finding it can answer, which is the point.
 */
record Pom(Path file, String text, String parentText) {

    static Pom read(Path file) throws IOException {
        var text = strip(Files.readString(file, UTF_8));
        var parentText = "";
        if (text.contains("<parent>")) {
            var rel = Pattern.compile("<parent>.*?<relativePath>([^<]*)</relativePath>", Pattern.DOTALL).matcher(text);
            var parentFile = file.getParent().resolve(rel.find() && !rel.group(1).isBlank() ? rel.group(1).strip() : "..");
            if (Files.isDirectory(parentFile)) parentFile = parentFile.resolve("pom.xml");
            if (Files.isRegularFile(parentFile)) parentText = strip(Files.readString(parentFile, UTF_8));
        }
        return new Pom(file, text, parentText);
    }

    static String strip(String xml) {
        return xml.replaceAll("(?s)<!--.*?-->", "");
    }

    /** The modules of an aggregator pom, or an empty list. */
    List<String> modules() {
        var out = new ArrayList<String>();
        var m = Pattern.compile("<module>([^<]+)</module>").matcher(text);
        while (m.find()) out.add(m.group(1).strip());
        return out;
    }

    /** The {@code <profile>} block whose id is {@code id}, or null. */
    String profile(String id) {
        for (var from = text.indexOf("<profile>"); from >= 0; from = text.indexOf("<profile>", from + 1)) {
            var to = text.indexOf("</profile>", from);
            if (to < 0) return null;
            var block = text.substring(from, to);
            if (block.contains("<id>" + id + "</id>")) return block;
        }
        return null;
    }

    /** The first {@code <plugin>} block, in {@code within}, whose artifactId is {@code artifactId}, or null. */
    static String plugin(String within, String artifactId) {
        if (within == null) return null;
        var at = within.indexOf("<artifactId>" + artifactId + "</artifactId>");
        if (at < 0) return null;
        var from = within.lastIndexOf("<plugin>", at);
        var to = within.indexOf("</plugin>", at);
        return from < 0 || to < 0 ? null : within.substring(from, to);
    }

    /** The text of the first {@code <tag>} in {@code within}, a ${property} resolved from this pom or its parent; null if absent. */
    String value(String within, String tag) {
        if (within == null) return null;
        var m = Pattern.compile("<" + tag + ">([^<]*)</" + tag + ">").matcher(within);
        if (!m.find()) return null;
        var v = m.group(1).strip();
        if (!v.startsWith("${") || !v.endsWith("}")) return v;
        var name = Pattern.quote(v.substring(2, v.length() - 1));
        for (var source : List.of(text, parentText)) {
            var resolved = Pattern.compile("<" + name + ">([^<]*)<").matcher(source);
            if (resolved.find()) return resolved.group(1).strip();
        }
        return v;
    }

    /** True for a value still holding an unresolved ${...}. */
    static boolean unresolved(String v) {
        return v != null && v.contains("${");
    }

    /** a.b.c compared numerically; anything unparsable counts as older. */
    static boolean atLeast(String version, int major, int minor) {
        var m = Pattern.compile("(\\d+)\\.(\\d+)").matcher(version == null ? "" : version);
        if (!m.find()) return false;
        var a = Integer.parseInt(m.group(1));
        return a > major || a == major && Integer.parseInt(m.group(2)) >= minor;
    }
}
