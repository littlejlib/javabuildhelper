package littlejlib.javabuildhelper.env;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import littlejlib.javabuildhelper.Os;

/** Free (available) physical memory in MB, read the way each OS reports it; -1 when it cannot be read. */
public final class Memory {

    private Memory() { }

    /** Below this a native build makes the machine swap (measured: 2 GiB peak for a small CLI, 4.5 GiB for a big JavaFX one). */
    public static final long LOW_MB = 3 * 1024;

    public static long freeMb() {
        try {
            if (Os.windows()) return Long.parseLong(last(run("powershell.exe", "-NoProfile", "-Command",
                    "(Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory"))) / 1024;
            if (Os.mac()) return mac(run("vm_stat"));
            var m = Pattern.compile("MemAvailable:\\s+(\\d+) kB").matcher(Files.readString(Path.of("/proc/meminfo"), UTF_8));
            return m.find() ? Long.parseLong(m.group(1)) / 1024 : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    /** vm_stat: (free + inactive + speculative) pages times the page size it states. */
    static long mac(String vmStat) {
        var size = Pattern.compile("page size of (\\d+) bytes").matcher(vmStat);
        var pageSize = size.find() ? Long.parseLong(size.group(1)) : 4096;
        var pages = 0L;
        for (var key : new String[] {"Pages free", "Pages inactive", "Pages speculative"}) {
            var m = Pattern.compile(key + ":\\s+(\\d+)").matcher(vmStat);
            if (m.find()) pages += Long.parseLong(m.group(1));
        }
        return pages * pageSize / (1024 * 1024);
    }

    static String run(String... command) throws Exception {
        var p = new ProcessBuilder(command).redirectErrorStream(true).start();
        var out = new String(p.getInputStream().readAllBytes(), UTF_8);
        p.waitFor();
        return out;
    }

    static String last(String out) {
        return out.strip().lines().reduce((a, b) -> b).orElse("").strip();
    }
}
