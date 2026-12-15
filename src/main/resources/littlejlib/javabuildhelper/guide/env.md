# GraalVM 25.4 and the MSVC toolchain, per process

Checked 2026-10-30 (install) and 2026-12-15 (builds) on Windows 11 x64. `javabuildhelper env` finds both (a GraalVM by the GRAALVM_VERSION in its release file, never by its folder name) and prints what it found; `javabuildhelper build [--quick]` uses them for one build process and nothing else. The folders of a given machine are in its machine notes (printed after this topic), never in this public text.

## Which GraalVM

- **Oracle GraalVM 25.4** is the innovation release `25.4.4.1.1`, based on JDK `25.0.4.1.1`, free for production under the GraalVM Free Terms and Conditions (GFTC). Anyone who charges for an app, or for a product bundling its binaries, builds with GraalVM Community Edition instead.
- Naming trap: in download URLs the innovation release is `25i4` and plain `25` is the **25.0 LTS line**. An install whose `release` file says `GRAALVM_VERSION="25.0.4"` is the LTS line, NOT 25.4. Check with `bin/java -version`: 25.4 prints `Oracle GraalVM 25.4.4.1.1+1.1`; `bin/native-image.cmd --version` prints `native-image 25.0.4.1.1 2026-08-18`.
- StaticFX (JavaFX in a native image) was verified here on 25.4; upstream now confirms 25.6 (25.6.5.1) with feature 1.4 and libs 27.0.1-1, and 25.6 needs feature 1.2 or later (guide javafx). `javabuildhelper env` takes 25.4 or newer and prefers the newest; the 25.0 LTS line is never picked.

## Download and verify

Windows x64: `https://gds.oracle.com/download/graal/25i4/latest/graalvm-jdk-25i4-25_windows-x64_bin.zip`, which redirects to the pinned build `graalvm-jdk-25i4-25.0.4.1.1_windows-x64_bin.zip` (388,808,349 bytes, 650 files, root folder `graalvm-25.4.4.1.1+1.1`). Use `curl.exe -fL --retry 20 --retry-all-errors -C -`.

- No published checksum could be retrieved (the documented `<url>.sha256` is 404 on every spelling, both hosts). Run `7z t` on the archive, compute the SHA-256 yourself and keep it as an unverified reference. Reference hash of the 2026-10-30 download, computed locally: `CF71435F04D67267563C40572C29BBEF017242DBB996A02BBE95A2E5AD5D761D`.
- Extract into its own new empty folder, then rename (for example `graalvm-25.4` in the machine's JDK folder).

## Never set JAVA_HOME, GRAALVM_HOME or PATH globally

- native-maven-plugin takes **`GRAALVM_HOME` before `JAVA_HOME`**, so an older global `GRAALVM_HOME` silently wins over the JDK on `PATH`; its log line "Found GraalVM installation from GRAALVM_HOME variable" names the one it used.
- Other tools on the machine rely on the global JDK.
- So a build sets all three for its own process only. That is what `javabuildhelper build` does.

## The Windows C toolchain

native-image needs `cl.exe` and `link.exe` plus the Windows SDK headers and libraries, with `INCLUDE` and `LIB` set: the "x64 Native Tools Command Prompt" of Visual Studio Build Tools, or a script that sets the same variables. Verified: MSVC `14.44.35207` with Windows SDK `10.0.26100.0` (Build Tools 2022, no IDE). Per build process, never globally. Whether native-image 25.4 finds Visual Studio by itself without this has not been tested.

## What a build process gets

```
<msvc environment script>                 INCLUDE, LIB, MSVC bin on PATH
GRAALVM_HOME=<graalvm 25.4 folder>
JAVA_HOME=%GRAALVM_HOME%
PATH=%GRAALVM_HOME%\bin;%PATH%
mvn -B -Pnative -DskipTests package [-Dnative.optimization=b]
```

then the library is copied from `target/<imageName>.dll` to `build/native/<imageName>.dll`, where the jrnative profile picks it up (guide pom).

## Settings

`~/littlejlib/javabuildhelper/settings.toml`:

```
graalvm.home = '<graalvm 25.4 folder>'     # found automatically when absent: a JDK folder holding native-image 25.4
msvc.env = '<script that sets INCLUDE, LIB and the MSVC PATH>'
guide.local = ['<private notes file>']     # printed after every topic
```

## Cost of a build

One at a time; never time startup while one runs. Under 8 GiB free the builder reserves 85% of system memory. Measured: a small CLI 2m44s to 3m18s at `-O2` (1m50s at `-Ob`), peak about 2 GiB; a JavaFX CLI with a daemon 5m25s to 5m40s at `-O2`, peak 4.5 GiB, on a 15 GB machine under other load. `javabuildhelper build` refuses a second build while one runs, and refuses to start with under 3 GB of RAM free unless given --force.
