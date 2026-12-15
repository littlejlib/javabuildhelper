# Testing a jr launcher with a native library

A green build proves nothing: missing metadata fails only when the lookup runs, and standalone-exe assumptions fail only when that path runs. Test the LAUNCHER (what the user runs), not the library alone, and test it before it replaces anything installed.

## Before anything: the launcher must actually run the library

- `<launcher> -Xjr:doctor` shows the config, the jar and the AOT cache; a library that failed to load falls back to the jar with one log line, so a slow "native" run is often the jar.
- `-Xjr:runtime=jvm` runs the jar for one run, for comparison; `-Xjr:runtime=native` is the default.

## The local download loop (until the plugin bakes a local path for the library)

The jrnative profile bakes the library as a URL (the release address) plus the zip's SHA-256, also for a local build. A fresh library is therefore unknown to jr until one run fetches it:

1. Build the library (`javabuildhelper build`) and the launcher (`mvn -Djrexe -Djrnative -Djr.nativeVerify=none package`).
2. Serve the plugin's output: `jwebserver -b 127.0.0.1 -p 8099 -d <project>/target/jr/native` (`jwebserver` comes with JDK 18+). jr accepts `http://127.0.0.1` and `http://localhost`; the checksum pins the content either way.
3. Run the launcher once with `-Xjr:native.url=http://127.0.0.1:8099/<name>-windows-x86_64-<sha8>.dll.zip`. jr downloads, checks and extracts it into `%USERPROFILE%\.jr\cache\native\<zip-sha256>\`.
4. Stop the server. From now on that launcher runs from the cache and never contacts the URL. A process the app starts itself (a daemon) finds the same cache entry.
5. Every rebuilt library has a new hash: repeat per build.

If the cache entry is missing or damaged later, jr falls back to the jar, which is a path source for a local launcher: the tool keeps working, only slower.

## What to run

- Every command, with the exit codes a script relies on (an unknown command, a refused operation): they must reach the shell.
- Every path that does reflection, resources, bundles, FFM or JNI; `-XX:MissingRegistrationReportingMode=Warn` on a run lists all metadata gaps at once.
- The resident part (a daemon, a tray): it starts, answers, shows the same build as the client, and stops. A daemon started by the app is the LAUNCHER again: check its process name is the app's.
- A window: open it, act, close; a GUI app gets a `--exit` self-test (show, fire the control, check, exit 0 or 3). A GUI image has no console: `cmd /c "app.exe > run.log 2>&1"` to see an exception. Look at a window with `PrintWindow`, never a screen copy.
- Against a scratch home where the app writes state (`-Duser.home=` reaches a JVM jar; for the library pass what the app needs in the environment of any process it starts: guide traps).
- What is NOT tested must be said in the PRP, with why.

## Install only after this

Stop the app's resident part, keep a backup of the installed launcher, copy, run the same checks on the installed copy (guide convert, step 12).
