# Make an app a jr launcher plus a GraalVM library, end to end

The order matters: each step assumes the one before it worked. Checked 2026-12-15 on a large picocli CLI with a resident daemon and a JavaFX window, and on a small picocli CLI; Oracle GraalVM 25.4.4.1.1, jr-maven-plugin 1.8.0, Windows 11 x64.

1. **Decide.** Is the start time or the RAM worth a 2 to 6 minute build, a 25 to 105 MB library and the metadata work? (guide decide). An app that already runs well as a jar through jr may stay a jar.
2. **The app runs as a jr app first,** as a jar: the jrexe profile with `jvmMode` dll, installed and working (guide jrapps). The jar stays the fallback for every platform without a library.
3. **The environment.** `javabuildhelper env` finds GraalVM 25.4 and the MSVC toolchain; fix what it reports (guide env).
4. **The native profile** exactly as in guide pom: `<sharedLibrary>true</sharedLibrary>`, no `<mainClass>`, its own `<finalName>`, `--exact-reachability-metadata`, `-R:MaxHeapSize`, the SDK `provided`, `src/native/java` added. If the project already has a native profile that builds an exe, convert it; do not add a second one.
5. **The entry classes** in `src/native/java`, copied from guide entry (not from another app). Point `jr_main` at a `run(args)` that returns the exit code; an app that exits through `System.exit` everywhere may call `main` (guide entry).
6. **Find the standalone-exe assumptions** in the app: anything that restarts the app with `-Xmx`, `-Xms`, `-Xmn` or `-D` arguments; its own updater, installer or uninstaller for "the native exe"; `java.home`. Under jr they go through `hostedByJr()` (guide entry). `javabuildhelper check` points at the usual places.
7. **`javabuildhelper check`** until it reports nothing you have not decided to accept.
8. **Build the library:** `javabuildhelper build --quick` (-Ob) while iterating, `javabuildhelper build` (-O2) to measure or ship. When this machine cannot (too little RAM, no toolchain), build it on a GitHub runner instead of waiting (guide ci, "When this machine cannot build"). Read and fix every metadata error the RUN produces (guide metadata), one annotation at the class that does the lookup.
9. **Build a launcher for this machine:** `mvn -Djrexe -Djrnative -Djr.nativeVerify=none package` (no `-Pnative`). It goes to `target/jr/`, not over the installed one.
10. **Run it from `target/jr/`** with the local loop (guide test): every command, every path that does reflection, resources or FFM, the daemon or background part, the window. Exit codes must reach the shell. Check the process name in Task Manager is the app's.
11. **Measure** with `javabuildhelper measure`, against the jar launcher and the machine's floor (guide measure). Build once with `-O2` before you measure.
12. **Install for this machine:** stop the app's resident part first (its daemon or tray), keep the installed launcher as a backup (`<app>.exe.bak-pre-<what>-<date>`), copy the new launcher over it, run the checks again on the installed copy. Never install the exe native-image produced.
13. **Release** when it is for other machines (guide release); a private repository: guide private-repos.
14. **Write back** what surprised you: `javabuildhelper learned "<what happened, the fix>"`.

What "done" means: the installed launcher runs the library (not the jar fallback), every path ran once, exit codes are right, the numbers are measured against the floor, and nothing in `check` is unexplained.
