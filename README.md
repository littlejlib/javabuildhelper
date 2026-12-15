# javabuildhelper

A command-line guide and checker for building, shipping and updating Java applications that run through [jr](https://github.com/jarrunner/jr): as a jar on a JVM, or as a GraalVM native shared library that jr runs inside its own process. It is written first for coding agents: run it with no arguments and it prints the page an agent should read before it touches a native profile, a `jr_main` entry, a release or an update path.

## What it does

- `javabuildhelper` (no arguments): the page for the agent: "instead of X, do Y", the hard rules, the verbs and the topics.
- `javabuildhelper guide <topic>`: one topic (deciding whether to go native, converting an app, the entry contract, the Maven profiles, the toolchain, reachability metadata, JavaFX with StaticFX, testing, measuring, traps, jr apps, releases, macOS, private repositories, CI).
- `javabuildhelper check [dir]`: checks a Maven project against the convention; exit 1 when a rule is broken, `--json` for scripts.
- `javabuildhelper env`: finds GraalVM (25.4 or newer, by its `release` file) and the C toolchain of the operating system.
- `javabuildhelper build [--quick]`: builds the project's native library with the toolchain set for that one process, one build at a time.
- `javabuildhelper measure <command>`: start-to-exit timing against this machine's floor.
- `javabuildhelper learned "<text>"` and `javabuildhelper journal`: a local journal of builds, measurements, checks, crashes and learnings in `~/littlejlib/javabuildhelper/`.

Machine-specific notes (folders, accounts) stay out of the tool: list them in `~/littlejlib/javabuildhelper/settings.toml` (`guide.local = ['<file>']`) and they are printed after every topic.

## Install

Windows: download `javabuildhelper.exe` from the [latest release](https://github.com/littlejlib/javabuildhelper/releases/latest) and run `javabuildhelper.exe install`. Update with `javabuildhelper update`. Elsewhere, run the jar with Java 25: `java -jar javabuildhelper.jar`.

## Status

Early (0.1). Tested on Windows 11 x64 (launcher and native library) and Linux (WSL Ubuntu: the jar, its tests, and `javabuildhelper build` producing a 16 MB library with GraalVM 25.4 in 4m24s); the test workflow runs the same tests on GitHub's Windows, Linux and macOS runners. The native library runs on Windows only, because jr runs native libraries on Windows only so far; elsewhere jr runs the jar.

## Build

`mvn package` (Java 25) builds and tests the jar. The native library: `javabuildhelper build` (or the `native` profile in a shell with GraalVM and the C toolchain set). The launcher: `mvn -Djrexe -Djrnative package`.

## Licence

Apache-2.0.
