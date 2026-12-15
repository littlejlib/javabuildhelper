package littlejlib.javabuildhelper.measure;

import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Wall-clock milliseconds from process start to exit, output discarded; one warm-up run is not counted. The child
 * gets an empty stdin and at most {@link #LIMIT_S} seconds a run, so a command that turns interactive (a mangled
 * argument, a prompt) fails the measurement instead of hanging it.
 */
record Timing(long best, long average, long worst, int exit) {

    static final long LIMIT_S = 120;
    static final File NO_INPUT = new File(System.getProperty("os.name", "").toLowerCase().contains("win") ? "NUL" : "/dev/null");

    static Timing of(List<String> command, int runs) throws Exception {
        once(command);
        var best = Long.MAX_VALUE;
        var worst = 0L;
        var sum = 0L;
        var exit = 0;
        for (var i = 0; i < runs; i++) {
            var started = System.nanoTime();
            exit = once(command);
            var ms = (System.nanoTime() - started) / 1_000_000;
            best = Math.min(best, ms);
            worst = Math.max(worst, ms);
            sum += ms;
        }
        return new Timing(best, sum / Math.max(1, runs), worst, exit);
    }

    static int once(List<String> command) throws Exception {
        var p = new ProcessBuilder(command)
                .redirectInput(ProcessBuilder.Redirect.from(NO_INPUT))
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        if (!p.waitFor(LIMIT_S, TimeUnit.SECONDS)) {
            p.descendants().forEach(ProcessHandle::destroyForcibly);
            p.destroyForcibly();
            throw new IllegalStateException(String.join(" ", command) + " did not finish within " + LIMIT_S + " s (is it waiting for input?)");
        }
        return p.exitValue();
    }

    @Override
    public String toString() {
        return "best " + best + " ms, average " + average + " ms, worst " + worst + " ms";
    }
}
