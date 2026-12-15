# Measuring start time and size

A number without the machine's floor and without the method is not a result. `javabuildhelper measure <exe> [args]` does all of the below and prints a block you can paste into a PRP.

## Method

- Warm-up launches first, then N runs (default 5, more on a noisy machine), each from process start to process exit, output discarded.
- Report best, average and worst. The BEST is the robust figure on a loaded machine; the ratio between two candidates measured in the same session is the result, the absolute milliseconds are not.
- Measure the machine's floor in the same session: a trivial process started the same way (`javabuildhelper measure` uses `cmd.exe /c exit 0`, or the command in the settings key `measure.floor`). Use a small NON-system exe as the floor (set `measure.floor`, for example `rg --version`): Windows starts its own System32 programs faster than ours, which antivirus scans (one session, 2026-12-15: sort.exe 46 ms, cmd.exe 110 ms, rg.exe 111 ms). On a machine at 75-85% RAM use the rg floor was 175 ms.
- Time with `javabuildhelper measure`, not a shell loop: a Git Bash loop around the same launcher added about 60 ms per launch (2026-12-15: 139 ms from the loop, 75-82 ms from measure, same build, same minute).
- Note the RAM in use at the time.
- Never measure while a native build or another heavy job runs; never compare numbers from different sessions.
- The program must finish by itself: a CLI prints and exits, a GUI app has a `--exit` self-test (show, act, check, exit).

## What to compare

- The jar through jr (`-Xjr:runtime=jvm` makes a library launcher run its jar for one run).
- The library through jr, with the launcher's checksum mode stated (`nativeVerify` crc32 adds about 80 ms per launch for a 100 MB library; `none` checks the size only).
- The floor.

## Numbers measured so far

- 2026-12-15, timed from a Git Bash loop, floor 175 ms (rg), RAM 75-85%: a picocli CLI with a 25 MB library 197 ms; a CLI with a 105 MB library (JavaFX inside) 339 ms with crc32, 197 ms without; the same CLI on its jar about 1.0-2.0 s.
- 2026-12-15, timed with javabuildhelper measure, floor 42 ms (rg), RAM 71%: a picocli CLI with a 14 MB library (-Ob, nativeVerify none) 75-82 ms; the same launcher on its jar 466 ms (from a loop).
- 2026-10-30 and 2026-12-05: guide decide.

## Size

Record the library size, its zip size (what a user downloads) and the change against the previous build. A sudden jump usually means a new dependency pulled into the reachable code (a JavaFX import in a CLI path, a logging framework); the build report (`--emit=build-report`, a local build only) says where the bytes are.
