package littlejlib.javabuildhelper.nativeimage;

import module java.base;
import littlejlib.javabuildhelper.Main;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CCharPointerPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.WordFactory;

/** The entry points a jr launcher calls in this --shared library: the canonical one of `javabuildhelper guide entry`. */
public final class JrEntry {

    private JrEntry() { }

    @CEntryPoint(name = "jr_main")
    static int jrMain(IsolateThread thread, int argc, CCharPointerPointer argv) {
        var args = new String[argc];
        for (var i = 0; i < argc; i++) args[i] = utf8(argv.read(i));
        System.setProperty("jr.hosted", "true");
        try {
            var code = Main.run(args);
            joinNonDaemonThreads();
            return code;
        } catch (Throwable t) {
            t.printStackTrace();
            return 1;
        } finally {
            System.out.flush();
            System.err.flush();
        }
    }

    @CEntryPoint(name = "jr_set_property")
    static void setProperty(IsolateThread thread, CCharPointer key, CCharPointer value) {
        System.setProperty(utf8(key), utf8(value));
    }

    @CEntryPoint(name = "jr_set_exit_callback")
    static void setExitCallback(IsolateThread thread, ExitCallback cb) {
        Runtime.getRuntime().addShutdownHook(new ExitHookThread(cb));
    }

    static String utf8(CCharPointer p) {
        var n = 0;
        while (p.read(n) != 0) n++;
        return CTypeConversion.toJavaString(p, WordFactory.unsigned(n), StandardCharsets.UTF_8);
    }

    static void joinNonDaemonThreads() throws InterruptedException {
        for (var t : Thread.getAllStackTraces().keySet())
            if (t != Thread.currentThread() && !t.isDaemon() && t.isAlive()) t.join();
    }
}
