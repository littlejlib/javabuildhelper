# The jr_main contract and the canonical entry class

Checked 2026-12-15 against jr 1.6+ (jr-maven-plugin 1.8.0) and Oracle GraalVM 25.4.4.1.1 on Windows 11 x64. jr's own reference is its `docs/apps.md`, section "Native images"; this topic is what an app must do.

## What jr calls

A jr launcher loads the library (built with `--shared`) and calls, in this order:

1. `graal_create_isolate` (exported by every `--shared` build).
2. `jr_set_property(thread, key, value)`, once per `io.github.jarrunner.jr.*` property (jr 1.6.0 and later), the same ones a JVM app gets as `-D` options, `exe` being the launcher's real path. Set each with `System.setProperty`, so jr-apputils (`JrApp`, `Updater`, `Install`) works exactly as on a JVM. Optional, but without it jr-apputils sees nothing.
3. `jr_set_exit_callback(thread, void(*)(void))`, optional: lets jr log an exit that went through `System.exit` (GraalVM's exit skips jr's own exit hook).
4. `jr_main(thread, argc, argv)`: UTF-8 arguments (the config's `app.args`, then the command line). Its return value is the process's exit code.

Anything that fails before `jr_main` is called (download, checksum, a library that does not load, no isolate) is one log line, and jr runs the jar on a JVM instead. After `jr_main` was called jr never runs the jar. jr never tears the isolate down.

## What the app must get right

- **Arguments are not runtime options.** A standalone native exe reads `-Xmx`, `-Xms`, `-Xmn` and `-D` itself; in a library every argument reaches `main`. Cap the heap at build time (`-R:MaxHeapSize=...`); never pass runtime options when the app starts another copy of itself (a daemon, a helper): pass the launcher's path and the app's own arguments only.
- **Return the exit code.** Preferred: the entry calls the app's `static int run(String[] args)` and returns its value. Accepted for an existing app that exits through `System.exit` in many places: call `main`; `System.exit` ends the launcher's process with that code (verified: codes reach the shell), and `jr_set_exit_callback` lets jr log it.
- **Wait for non-daemon threads before returning.** On a JVM the process lives while they do; jr returns when `jr_main` returns.
- **Flush stdout and stderr before returning.** Output still in a buffer when the process ends is lost.
- **Know when you are hosted by jr.** The entry sets a property (below) so app code can tell "a library inside a jr launcher" (jr does install, update and uninstall) from "a standalone native image" (`org.graalvm.nativeimage.imagecode` is set in both).

## The canonical entry (copy THIS, not another app's copy)

Three classes in a source folder that only the native profile adds (`src/native/java`, through build-helper-maven-plugin `add-source`), because they need `org.graalvm.sdk:nativeimage` (scope `provided`) to compile and a plain `mvn package` must not. Package `<app>.nativeimage`; replace `<app>` and `App.run`.

```java
package <app>.nativeimage;

import module java.base;
import <app>.App;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CCharPointerPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.WordFactory;

/** The entry points a jr launcher calls in this --shared library (javabuildhelper guide entry). */
public final class JrEntry {

    private JrEntry() { }

    @CEntryPoint(name = "jr_main")
    static int jrMain(IsolateThread thread, int argc, CCharPointerPointer argv) {
        var args = new String[argc];
        for (var i = 0; i < argc; i++) args[i] = utf8(argv.read(i));
        System.setProperty("jr.hosted", "true");
        try {
            var code = App.run(args);          // or: App.main(args); var code = 0;  (an app that exits through System.exit)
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
```

```java
package <app>.nativeimage;

import org.graalvm.nativeimage.c.function.CFunctionPointer;
import org.graalvm.nativeimage.c.function.InvokeCFunctionPointer;

/** jr's void(*)(void), called when the app exits through System.exit. */
public interface ExitCallback extends CFunctionPointer {
    @InvokeCFunctionPointer
    void invoke();
}
```

```java
package <app>.nativeimage;

/** Calls jr's exit callback from a shutdown hook. */
public final class ExitHookThread extends Thread {
    final ExitCallback cb;
    ExitHookThread(ExitCallback cb) { this.cb = cb; }
    @Override public void run() { cb.invoke(); }
}
```

App code tells the cases apart with one helper:

```java
static boolean nativeImage() { return System.getProperty("org.graalvm.nativeimage.imagecode") != null; }
static boolean hostedByJr()  { return nativeImage() && "true".equals(System.getProperty("jr.hosted")); }
```

Use `hostedByJr()` wherever the app would otherwise start itself with runtime options, or update or uninstall "its own exe": under jr those are the launcher's job.

## Status of the shared artifact

A shared artifact carrying these three classes (so the copies stop drifting) is planned in jr-apputils. Until it exists, copy the code above, and `javabuildhelper check` compares your copy with it.
