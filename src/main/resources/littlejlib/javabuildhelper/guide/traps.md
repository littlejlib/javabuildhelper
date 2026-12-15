# Traps: everything that cost real time once

Each item happened. The date says when it was checked and on what. Add to this list with `javabuildhelper learned "<what happened, the fix>"`; never keep two versions of one rule.

## jr-hosted native libraries (checked 2026-12-14/15: Oracle GraalVM 25.4.4.1.1, jr-maven-plugin 1.8.0, Windows 11 x64)

- **A native profile that skips shade leaves a THIN jar, and under the normal name it overwrites the full jar a running jr launcher uses.** A launcher built with `source=path` runs `target/<artifact>-<version>.jar`; `mvn -Pnative package` replaced that 18 MB jar with a 2 MB one, and every command of the live tool died with `NoClassDefFoundError`. Give the native profile its own `<finalName>` (`${project.artifactId}-native`) or its own build directory. Repair: a plain `mvn package` rebuilds the full jar. `javabuildhelper check` refuses a native profile without its own output name.
- **Code written for a STANDALONE native exe breaks inside a jr-hosted library.** A standalone exe takes `-Xmx`, `-Xms`, `-Xmn` and `-D` as runtime options; in a shared library every argument reaches `main`. A CLI that restarted itself as a daemon with `-Duser.home=... -Xms16m -Xmx768m -Xmn48m --daemon` was rejected by its own argument parser ("Unknown options") and the daemon never started. Inside jr: pass only the app's own arguments; the heap is `-R:MaxHeapSize` at build time; tell the two cases apart with a flag the entry point sets (guide entry).
- **A standalone native exe's own updater and uninstaller must step aside under jr.** jr brings install, update and uninstall (through jr-apputils); code that replaces "its own exe" would replace the launcher.
- **The plugin bakes only a URL for the library** (the release address plus the zip's SHA-256), also with `source=path`. Locally: serve the plugin's output folder with `jwebserver -b 127.0.0.1 -p 8099 -d target/jr/native` and run the launcher once with `-Xjr:native.url=http://127.0.0.1:8099/<zip>`. jr then keeps the library in `%USERPROFILE%\.jr\cache\native\<zip-sha256>\` and never contacts the URL again. Every rebuilt library is a new hash, so the loop repeats per build (guide test).
- **`nativeVerify` crc32 costs real time on a big library:** about 80 ms per launch for a 105 MB library. Build a launcher for local use with `-Djr.nativeVerify=none` (size check only); releases keep the default.
- **Library size dominates start time.** A JavaFX app carries StaticFX's libraries: 105 MB, against 25 MB for a picocli CLI. On a loaded machine where a trivial exe takes 175 ms: the 25 MB CLI 197 ms, the 105 MB app 339 ms with crc32 and 197 ms without.
- **`System.exit` inside `jr_main` ends the launcher's process with that code.** Verified: codes 2 and 4 reached the shell. jr's own exit hook is skipped, which is what `jr_set_exit_callback` is for. Acceptable for an existing app that exits through `System.exit` in many places; for new code have the entry call a `run(args)` that returns the code (guide entry).
- **The entry class was copied into nine apps and drifted:** one always returns 0, one has no exit callback and no thread join, one flushes stdout and the others do not. Use the canonical one (guide entry); `javabuildhelper check` compares.
- **jr-apputils calls Windows through FFM** (install, the user PATH, uninstall), so an app that uses it from a native library needs the downcall entries in its `reachability-metadata.json` (`foreign`, one per distinct signature) and the build argument `--enable-native-access=ALL-UNNAMED`. Without them `install` dies at its first call with `MissingForeignRegistrationError: Cannot perform downcall with leaf type (long,long,int,long,long)int` (2026-12-15). Copy the list from an app that already ships `install` from a library, or add each entry the error prints; it names only the first missing one, so run install, update and uninstall once each.
- **A missing registration is a Java `Error`, not an `Exception`:** picocli does not hand it to an execution-exception handler, so a crash report or journal that relies on that handler never sees it. Catch `Throwable` around `execute` as well (2026-12-15).
- **The first JavaFX window inside a library-hosted daemon took about 8 s** (one measurement): StaticFX initialises on first show. Prewarm it if the first open matters.

## Toolchain and build (checked 2026-10-30, Oracle GraalVM 25.4.4.1.1, Windows 11 x64)

- **`GRAALVM_HOME` beats `JAVA_HOME` and `PATH`.** native-maven-plugin reads `GRAALVM_HOME` first, so an older GraalVM exported globally silently builds with the wrong version while `java -version` looks right. Set the three per process (guide env). The plugin's log line "Found GraalVM installation from GRAALVM_HOME variable" names the one it picked: check it.
- **`25` is not `25.4`.** In download URLs `25` is the 25.0 LTS line and `25i4` the 25.4 innovation release. A local "graalvm-25" folder is probably the LTS line.
- **No published checksum for 25i4.** The documented `<url>.sha256` returned 404 for every spelling. Run `7z t`, record a locally computed hash, say it is unverified.
- **A batch file splits arguments at `=`.** `build.cmd app -Dnative.optimization=b` reaches Maven as `-Dnative.optimization` and `b` ("Unknown lifecycle phase b"). Take the rest of the line with `for /f "tokens=1,* delims= " %%a in ("%*") do set REST=%%b`. (`javabuildhelper build` has no batch layer.)
- **`<fallback>false</fallback>` is obsolete** since GraalVM 25.1 (fallback images were removed); leave it out.
- **Builds are heavy and the builder grabs RAM:** with under 8 GiB free it reserves 85% of system memory. A small CLI 2m44s to 3m18s at `-O2` (1m50s at `-Ob`), a JavaFX app 4m16s at `-O2` (2m31s at `-Ob`), a large JavaFX CLI with a daemon 5m25s to 5m40s at `-O2` with a 4.5 GiB peak. `-Dnative.optimization=b` while iterating, `-O2` for what you measure or ship, one build at a time, never time startup while a build runs.
- **native-image on Windows needs MSVC on the build process's `PATH`, `INCLUDE` and `LIB`.** Per process, not globally.
- **On Windows a file named `claude.md` IS `CLAUDE.md`** (file names ignore case): Claude Code loads it as a memory file for that folder, and a global git ignore of `CLAUDE.md` silently keeps it out of every commit, so a resource of that name never reaches the released jar (2026-12-15). Never name a file claude.md in a project.
- **`native-image --version` names the JDK on its FIRST line (`native-image 25.0.4.1.1` for GraalVM 25.4) and the GraalVM release on its SECOND (`Oracle GraalVM 25.4.4.1.1`).** A check on the first line rejects the right GraalVM; match the second (2026-12-15).
- **`graalvm/setup-graalvm` with `java-version: '25'` gives Oracle GraalVM 25.0.x, the LTS line, not 25.4** (2026-12-15): the same "25 is not 25.4" trap as a local folder name, on a runner. Download the release you verified (guide ci) and check `native-image --version` in the workflow; then run the result before shipping it.
- **In a cmd script or a `shell: cmd` workflow step, start every `.cmd` with `call`** (`call native-image ...`, `call mvn ...`): without it cmd hands control to the first one and never returns, so the rest never runs and the step "succeeds". A runner build finished in 0 seconds with no library this way (2026-12-15).
- **From Git Bash, `cmd.exe //c "script.cmd"` does not find a script in the current directory.** Call it by full path, or from PowerShell.
- **Git Bash rewrites a bare `/c` argument into the path `C:/`** (2026-12-15): `cmd.exe /c exit 3` reached Windows as `cmd.exe C:/ exit 3`, which opened an interactive cmd that waited on its stdin for ever. Write `//c`, or set `MSYS_NO_PATHCONV=1` for that command. `javabuildhelper measure` gives every child an empty stdin and a 120 s limit for this reason.
- **Several git worktrees of one multi-module project share `~/.m2`.** A single-module native build (`-pl cli` without `-am`) can link against classes another worktree installed. Build through the reactor: `mvn -Pnative -pl <module> -am package`.

## Metadata (checked 2026-10-30 and 2026-12-04)

- **Exact mode (`--exact-reachability-metadata`) is the right default, and it turns harmless misses into hard errors.** A lookup meant to fail (an optional class probed with `Class.forName`, a probed file) throws a `Missing*RegistrationError`, which `catch (ClassNotFoundException)` does not catch. FXML with `<?import javafx.scene.control.*?>` makes `FXMLLoader` probe `javafx.scene.control.VBox` first and the app died at load. Use explicit imports in FXML, or register each probe by exact name next to the generated entries, e.g. in `reflect-config.json`: `[{ "condition": { "typeReachable": "<view class>" }, "name": "javafx.scene.control.VBox" }]`. Reported upstream as HebiRobotics/reachability-annotations#7 (2026-10-31): check it before relying on the workaround.
- **Compiling an `@FXML` controller needs `org.openjfx:javafx-fxml`**; `javafx-controls` does not bring it.
- **The annotation processor does not cover FFM.** A `downcallHandle` without a `foreign` entry fails at the first call, not at build time. Downcalls made by a library you depend on need your own entries too, one per distinct signature, read off its `FunctionDescriptor`s (`ADDRESS` is `void*`, `JAVA_INT` is `jint`, `JAVA_LONG` is `jlong`).
- **Annotation processors run only with `annotationProcessorPaths` on JDK 23+.** A plain dependency on the processor jar silently generates nothing.
- **A green native build proves nothing about metadata.** Missing registrations fail only when the lookup runs: run every path, and have the app test itself.
- **Generated metadata is not cleaned when the output format changes.** Delete `META-INF/native-image/reachability-generated` first.
- **A metadata file deleted from `src/main/resources` stays in the image until `target` is cleaned**, so an A/B test silently builds both times with it. `clean` between the two builds.
- **picocli-codegen writes an empty `proxy-config.json`**, which 25.4 reports as the deprecated `DynamicProxyConfigurationResources` option. Harmless.
- **`ObjectMapper.valueToTree(Map.of(...))` needs reflection on JDK map classes**; build the tree with the node factory instead. Jackson 2.x also probes `com.fasterxml.jackson.databind.ext.Java7SupportImpl` by its no-argument constructor: register that one by hand.

## Running and testing (checked 2026-10-30 and 2026-12-05)

- **A GUI image has no console on Windows.** stdout and stderr go nowhere and a crash looks like "the window never appeared". Run it as `cmd /c "app.exe > run.log 2>&1"`, or build with `-Djfx.static.gui=false`.
- **Give a GUI app a `--exit` self-test** instead of testing by eye: show the stage, fire the button programmatically, compare, `System.exit(3)` on mismatch.
- **To look at a window, ask it to paint itself (`PrintWindow(hwnd, hdc, 2)`); never copy a screen rectangle**, which captures whatever sits on top.
- **A JDK AOT cache cannot be built from a classpath with a directory on it** ("Cannot have non-empty directory in paths"): put the app in a jar. The failed run then measures a JVM with no cache and looks like "AOT does nothing".
- **For a tiny CLI, a launcher with an AOT cache is no faster than the plain JVM** (guide measure); do not assume it.
- **A native image does not pass its own `-D` options to a process it starts.** A native CLI tested against a scratch home started its JVM helper in the REAL home. Pass the value explicitly: `JAVA_TOOL_OPTIONS=-Duser.home=<value>` in the child's environment.
- **`System.getProperty("java.home")` is null in a native image.** `System.getProperty("org.graalvm.nativeimage.imagecode") != null` tells native from JVM.
- **Windows PowerShell 5.1 runs on .NET Framework:** `ProcessStartInfo.ArgumentList` does not exist; build the `Arguments` string with quotes.
- The JavaFX warning "Unsupported JavaFX configuration: classes were loaded from 'unnamed module'" also prints from the native image. Harmless.

## Shared libraries (checked 2026-12-04)

- **The Maven plugin builds one with `<sharedLibrary>true</sharedLibrary>`** (no `mainClass`); the output is `target/<imageName>.dll`. A picocli CLI of about 50 classes: 1m16s at `-Ob` (19 MB), 2m00s at `-O2` (25 MB, 10 MB zipped).
- **Entry points need `org.graalvm.sdk:nativeimage` (scope `provided`) at compile time**, so keep the `@CEntryPoint` class in a separate source folder added only by the native profile, or a plain `mvn package` stops compiling.
- **`CTypeConversion.toJavaString(ptr, length, charset)` takes an `UnsignedWord`, not a `long`.** Count the bytes up to the NUL yourself and pass `WordFactory.unsigned(n)`.

## A tray app with FFM and no JavaFX (checked 2026-12-08)

- **No console window:** build args `-H:NativeLinkerOption=/SUBSYSTEM:WINDOWS` and `-H:NativeLinkerOption=/ENTRY:mainCRTStartup` (for a standalone image; a jr launcher decides console or GUI itself). Redirected stdout and stderr still work.
- A window-procedure upcall made with `findVirtual` on a bound instance, with an `upcalls` entry and a `reflection` entry for the method plus every downcall signature, ran every path first time under exact mode: 15.7 MiB, `-O2` in 1m47s, private bytes 15-19 MB at run time.

## Network

- Oracle's download host and GitHub dropped intermittently (`Could not resolve host`, `early EOF`). Use `curl.exe -fL --retry 20 --retry-all-errors -C -` and check the exit status, not the absence of output (`curl -s` hid a failed download as "no file").

## Superseded

- "Prefer building in CI" (2026-12-05) is superseded by the CI rule of 2026-12-14: build here for use here; GitHub Actions only for what this machine cannot do (guide ci).
