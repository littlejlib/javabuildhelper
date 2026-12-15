# Native builds and GitHub Actions

Decided 2026-12-14: Actions are a budget, not a playground. Run there only what this machine cannot do.

## When to use a runner

- **A clean-machine proof:** an empty profile and an empty `~/.m2`, to show the build needs nothing that exists only on the developer's machine.
- **Another operating system:** the macOS runner (guide macos), Linux.
- **A release** that must be built and published from a clean source (guide release).

A build for use on THIS machine is built here (`javabuildhelper build`), unless the machine cannot carry it (check free RAM first; the builder takes up to 85%). Measured 2026-12-14: a large JavaFX CLI's native build took 6:00 here on a loaded 15 GB machine against 3:15 for the same build step on a runner; the local build was still the right call, because the runner adds a commit, a push and a download, and a hung run once held a runner for 6 hours.

## Rules for a workflow

- Every step serves a decision or a proof. Size reports, comparisons with another variant, packed (UPX) copies, experiments and timing tables are one-off measurements: run them once by hand, write the answer down, and delete the step.
- No `continue-on-error` experiments: a step allowed to fail is a step nobody reads.
- No UPX, anywhere.
- Artifacts hold the library or executable and its `SHA256SUMS`, nothing else; a build report comes from a local build.
- Narrow triggers: `workflow_dispatch`, or a branch pattern pushed on purpose (`native-**`); never every push of every branch.
- `timeout-minutes` on every job: about twice the measured time, never the 360-minute default.
- A failed run is diagnosed from its log (`gh run view <id> --log-failed`) before anything is run again.
- The first lines of every workflow file are an audit header: what it proves or produces, its trigger, its expected minutes from a real run with the date ("estimated" until re-run).

## A native job

- `graalvm/setup-graalvm` with `distribution: graalvm`, `java-version: '25'`, Maven cache; `ilammy/msvc-dev-cmd` on Windows; then `mvn -B -ntp -Pnative -DskipTests package`.
- Test what was built on a profile nothing has installed into: run its commands with a scratch home, install it, uninstall it.
- Check the organisation's Actions minutes before adding or re-running a heavy job.
