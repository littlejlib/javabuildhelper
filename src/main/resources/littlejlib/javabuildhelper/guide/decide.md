# Is a native library worth it for this app?

GraalVM is for the least impact on start time and RAM. jr is for the update path, the download size and the user experience, and it runs the jar when there is no library. So the question is only whether the library's gain is worth its cost for THIS app.

## What it gains (measured; best of several runs, on a loaded Windows 11 x64 machine)

- A small CLI (folder scan plus one FFM call): JVM 205-222 ms, JVM with an AOT cache 182-194 ms, jr with its AOT cache 223 ms, native 60-64 ms. About 3 times faster; an AOT cache does not rescue a tiny CLI, native does (2026-10-30).
- A picocli plus Jackson client CLI: `--version` 61 ms and 18 MB peak working set native, against 922 ms and 77 MB on `java -jar`; a request round trip 77-96 ms against 1.3-1.5 s (2026-12-05).
- A JavaFX window (FXML, CSS, controller) to first window: JVM 3.1-3.3 s, JVM with an AOT cache 2.0-2.25 s, native 0.45-0.50 s. About 7 times faster (2026-10-30). Inside a jr-hosted library: window 0.5-0.6 s after a warm launch, 1.2 s the first time (2026-12-09).
- A large picocli CLI with a resident daemon and a JavaFX picker, through jr: 1-2 s per command on the jar, 197 ms on the library with `nativeVerify` none, on a machine whose floor (a trivial exe) was 175 ms (2026-12-15).
- Upstream, a large JavaFX desktop app: first window 3.6 s on the JVM against 0.5 s native, private memory 1424 MB against 634 MB.

## What it costs

- A build per change: 1-2 minutes for a small CLI at `-Ob`, 3-6 minutes at `-O2`, and up to 85% of the machine's RAM while it runs.
- The metadata loop: every reflective lookup, resource and FFM call registered, and every path run once (guide metadata).
- Size: 15-25 MB for a CLI, 40-105 MB for a JavaFX app (StaticFX's libraries), zipped to about 40% for download.
- One library per platform; jr runs it on Windows only so far (elsewhere it runs the jar).
- Peak throughput of a long-running, compute-heavy program can be lower (no JIT); not measured here.
- The GraalVM Free Terms and Conditions: no fee may be charged for the binaries or a product that bundles them (use GraalVM CE for that).

## The rule of thumb

- A CLI that agents or scripts call many times: yes, the call count pays for the build.
- A GUI that must come up fast, or a resident tool whose RAM matters: yes.
- A long-running server or a compute-heavy batch job: usually no; measure first.
- An app changed many times a day by one person: build the library at release time, use the jar while iterating.
- Whatever the answer, measure before and after (guide measure) and write the numbers into the PRP.
