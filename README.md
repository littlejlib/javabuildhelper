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

- Windows: `curl.exe -fLo javabuildhelper.exe https://github.com/littlejlib/javabuildhelper/releases/latest/download/javabuildhelper.exe`, then `.\javabuildhelper.exe install` (a per-user install, first on the user PATH; no administrator rights).
- macOS: `curl -fLo /tmp/javabuildhelper https://github.com/littlejlib/javabuildhelper/releases/latest/download/javabuildhelper && chmod +x /tmp/javabuildhelper && /tmp/javabuildhelper install` (copies it to `~/.local/bin`).
- Linux: the same with `javabuildhelper-linux-$(uname -m)`.

`install` also makes Claude Code aware of the tool: it writes `javabuildhelper.md` into Claude Code's config folder (`CLAUDE_CONFIG_DIR`, else `~/.claude`) and imports it from `CLAUDE.md`, so new sessions run `javabuildhelper` first (`--no-claude` skips that; `javabuildhelper claude --remove` and `uninstall` undo it). Update with `javabuildhelper update`. The launchers need Java 25 for the jar; jr offers to download one when none is found. Without a launcher: `java -jar javabuildhelper.jar`.

No memory or no toolchain for a native build on your machine? Build the library on a GitHub runner: `javabuildhelper guide ci` has the workflow and the three commands.

## Status

Early (0.1). Tested on Windows 11 x64 (the launcher with its native library, which was built on a GitHub runner: every verb, install, uninstall, self-update, the Claude Code wiring), on GitHub's Windows and Linux runners (tests, verbs, and each OS's own launcher), and on Linux in WSL (tests, verbs, and a native build). The macOS binary is built and released but has not run yet: GitHub had no macOS runner free on 2026-12-15. The native library runs on Windows only, because jr runs native libraries on Windows only so far; elsewhere jr runs the jar.

## Build

`mvn package` (Java 25) builds and tests the jar. The native library: `javabuildhelper build` (or the `native` profile in a shell with GraalVM and the C toolchain set). The launcher: `mvn -Djrexe -Djrnative package`.

## Licence

Apache-2.0.
