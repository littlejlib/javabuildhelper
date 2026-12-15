# JavaFX in a native library: StaticFX

Checked 2026-10-30 (standalone image) and 2026-12-09 (shared library) on Windows 11 x64, Oracle GraalVM 25.4.4.1.1, JavaFX 27. Built and run. Versions re-checked against Maven Central and the upstream README on 2026-12-15.

Sources: https://github.com/HebiRobotics/jfx-static-feature (README; `jfx-static-examples/example-hellofx` is the minimal project to copy), https://ennerf.github.io/2026/09/18/JavaFX-27-Native-Image-on-a-Raspberry-Pi-5.html, Maven Central group `us.hebi.graalvm`.

## What it is

A GraalVM `Feature`, the statically linked JavaFX native libraries and about 1,000 reflection, JNI and resource entries for JavaFX itself, so a JavaFX app becomes native with the stock native-maven-plugin. No source patches; the archives match the official OpenJFX release commit. Not covered: `javafx.media` and `javafx.web` (linked dynamically, their libraries must sit beside the binary), Swing and AWT metadata (yours to supply). Gluon Substrate is not needed.

## Versions that go together (checked on Maven Central and the upstream README, 2026-12-15)

- **The archives follow the JavaFX release exactly:** `jfx-static-libs:27` pairs with `org.openjfx:27` jars and with nothing else (not `27.0.1`); a bugfix of the archives gets a suffix (`27.0.1-1`). Matching versions are enforced at build time.
- **The feature is versioned on its own** and supports GraalVM 25.0.1 and later; upstream recommends the latest. **GraalVM 25.6 changed how built-in JNI libraries are linked and needs feature 1.2 or later: an older feature aborts the build.**
- Confirmed by upstream on all platforms (newest first): libs `27.0.1-1` + feature `1.4` + Oracle GraalVM `25.6` (25.6.5.1), the current pairing; libs `27.0.1-1` + feature `1.2`/`1.3` + 25.6; libs `27.0.1` + feature `1.1.1` + 25.5 or 25.4; libs `27-2` + feature `1.1.1` + 25.4; libs `27-1`/`27` + feature `1.0` + 25.4; libs `26.0.2(-1)` + feature `1.0` + 25.3.
- **Verified here:** libs `27-2` + feature `1.1.1` on Oracle GraalVM 25.4.4.1.1 (a standalone image 2026-10-30, a shared library 2026-12-09, a 105 MB CLI library 2026-12-15). Moving to 25.6 means feature 1.4 and libs 27.0.1-1 together, and a full run of every view afterwards.
- Feature 1.2 removed the AWT it used to include; an app that uses AWT or Swing supplies that metadata itself.
- Intel Macs are limited to GraalVM 25.0.1, the last release for macOS x86_64.
- `org.graalvm.buildtools:native-maven-plugin`: 1.1.18 verified here, 1.1.21 is the latest (2026-12-09).
- If the app's jar uses another JavaFX version (for example 25.x), the native profile moves JavaFX to the StaticFX release for the image only.
- The reference project for OUR case is upstream's `jfx-static-examples/example-jfx-library` (hellofx as a shared library for a native host): copy its profiles, not the standalone examples'.

## pom

In the native profile (guide pom), add:

```xml
<properties>
  <javafx.version>27</javafx.version>
  <jfx.static.version>27-2</jfx.static.version>
  <jfx.static.feature.version>1.1.1</jfx.static.feature.version>
</properties>
<dependencies>
  <dependency><groupId>us.hebi.graalvm</groupId><artifactId>jfx-static-feature</artifactId><version>${jfx.static.feature.version}</version></dependency>
  <dependency><groupId>us.hebi.graalvm</groupId><artifactId>jfx-static-libs</artifactId><version>${jfx.static.version}</version><scope>runtime</scope></dependency>
</dependencies>
```

The feature and its metadata are picked up from the class path; no extra build arguments. Add `javafx-fxml` only if you load FXML (`javafx-controls` does not bring it).

- Use a separate `Launcher` class whose `main` calls `Application.launch(App.class, args)`, not the `Application` subclass as the main class.
- A standalone image containing an `Application` subclass is built as a GUI-subsystem exe on Windows; the build option `-Dstaticfx.gui=false` (or `auto`, `true`; the old name `jfx.static.gui` still works) overrides it. **It has no effect on a shared library**: inside a jr launcher the launcher decides console or GUI, so drop the option from a library profile.
- Linux: run time needs `libgtk-3-0 libxtst6 libgl1` (Debian/Ubuntu), build time `libgtk-3-dev libxtst-dev libgl1-mesa-dev`. No display server is needed: the headless glass platform with the software pipeline (`-Dglass.platform=Headless -Dprism.order=sw`) renders images over SSH or on a runner.
- macOS: the first thread must be handed to Cocoa. `Application.launch` works (a substitution does the handoff); `Platform.startup` called from `main` would hang and now fails fast. A shared library whose host owns the main thread needs a launcher that keeps the first thread in a run loop (upstream's native-launchers-maven-plugin). jr runs the jar on macOS today, so this matters once jr runs libraries there.

## In a shared library (2026-12-09)

- StaticFX works with `<sharedLibrary>true</sharedLibrary>`: `Application.launch` from the `jr_main` entry, no extra metadata. The build writes `awt.dll`, `java.dll`, `jvm.dll` and others beside the library; a window with a label, table and canvas snapshot ran with the one library alone in an empty folder.
- Window shown 0.5-0.6 s after a warm launch (1.2 s first), 70-85 MB working set, 95-104 MB private, `-R:MaxHeapSize=64m`.
- In a resident daemon the first window took about 8 s (2026-12-15, one measurement): prewarm the stage if the first open matters.
- The library is large (105 MB for a big CLI with a picker), which costs start time on every command, not only the ones that open a window (guide measure).

## Your own views

StaticFX's metadata covers JavaFX only. FXML controllers and CSS-named skins need `@ReachableFxView` / `@ReachableFxResources` (guide metadata). Use explicit imports in FXML (`<?import javafx.scene.layout.VBox?>`), never wildcards: in exact mode the loader's probe of a wildcard package kills the app.

## Traps

- `javafx-*` and `jfx-static-libs` must be the same release.
- Without a console the exception is invisible: `cmd /c "app.exe > run.log 2>&1"`.
- Missing JNI metadata can crash with a segmentation fault instead of an exception; missing rendering resources can silently produce artefacts. Exact mode, and run every view.
- Tracing-agent metadata goes stale; the annotations regenerate theirs on every compile.
- Give a GUI a `--exit` self-test; look at a window with `PrintWindow`, never a screen copy.
