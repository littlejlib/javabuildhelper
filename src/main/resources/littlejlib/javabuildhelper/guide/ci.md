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

## When this machine cannot build: build the library on a runner

Too little free RAM (`javabuildhelper build` refuses under 3 GB; the builder takes up to 85%) or no toolchain is exactly what a runner is for. Do not wait for memory, and do not ask the user to close their applications first: build it on a runner, bring the library back, and carry on locally. (Seen 2026-12-15: an agent with a ready project and 2.1 GB free told the user to free 10 GB and come back.)

1. Anything that needs this machine happens here first, on the JVM, which is light: run the tracing agent or the app's own paths to gather reachability metadata (for example an app that needs a logged-in session), commit the metadata. The runner only compiles.
2. Commit and push: the runner builds the pushed commit, never local changes. The workflow below must be on the default branch to be dispatched.
# CI AUDIT (javabuildhelper guide ci): purpose = build the GraalVM native library when the developer's machine cannot
# (too little RAM, no toolchain); the library comes back as a one-day artifact. Trigger = by hand only.
# Measured 2026-12-15: build step about 2 min at -O2, job about 2.5 min (before the GraalVM 25.4 download was added).
name: native-library

on:
  workflow_dispatch:
    inputs:
      optimization:
        description: 'native-image optimization: b (quick, for iterating) or 2 (to measure or ship)'
        default: 'b'

jobs:
  windows:
    runs-on: windows-latest
    timeout-minutes: 20
    steps:
      - uses: actions/checkout@v5
      - name: cache Oracle GraalVM 25.4 and the Maven repository
        uses: actions/cache@v4
        with:
          path: |
            graal
            ~/.m2/repository
          key: graalvm-25.4.4.1.1-windows-${{ hashFiles('pom.xml') }}
          restore-keys: graalvm-25.4.4.1.1-windows-
      - name: Oracle GraalVM 25.4 (setup-graalvm's java-version 25 installs the 25.0 LTS line, which is never used)
        shell: pwsh
        run: |
          if (-not (Test-Path graal)) {
            curl.exe -fsSL --retry 10 --retry-all-errors -o graal.zip https://gds.oracle.com/download/graal/25i4/latest/graalvm-jdk-25i4-25_windows-x64_bin.zip
            New-Item -ItemType Directory -Force graal | Out-Null
            tar -xf graal.zip -C graal
            Remove-Item graal.zip
          }
          $h = (Get-ChildItem graal -Directory | Select-Object -First 1).FullName
          "GRAALVM_HOME=$h" >> $env:GITHUB_ENV
          "JAVA_HOME=$h" >> $env:GITHUB_ENV
          "$h\bin" >> $env:GITHUB_PATH
      - uses: ilammy/msvc-dev-cmd@v1
      - name: build the native library
        shell: cmd
        run: |
          native-image --version | findstr /R /C:"Oracle GraalVM 25\.[4-9]" /C:"Oracle GraalVM 2[6-9]\." || (echo GraalVM older than 25.4: the 25.0 line is never used, see javabuildhelper guide env & exit /b 1)
          call mvn -B -ntp -Pnative -DskipTests -Dnative.optimization=${{ inputs.optimization }} package
      - uses: actions/upload-artifact@v5
        with:
          name: native-library
          path: target/*.dll
          if-no-files-found: error
          retention-days: 1
4. The three commands (from the project folder):

```
gh workflow run native-library.yml -f optimization=b
gh run watch $(gh run list --workflow native-library.yml --limit 1 --json databaseId -q ".[0].databaseId") --exit-status
gh run download $(gh run list --workflow native-library.yml --limit 1 --json databaseId -q ".[0].databaseId") -n native-library -D build/native
```

5. **Run what the runner built HERE before anything uses or ships it.** Then, as after `javabuildhelper build`: the launcher (`mvn -Djrexe -Djrnative -Djr.nativeVerify=none package`), the local download loop and every path (guide test). The launcher needs no GraalVM and little RAM.

- In a `shell: cmd` step every `.cmd` (`native-image`, `mvn`) is started with `call`: without it cmd hands control to the first one and never comes back, so the step "succeeds" in 0 seconds having built nothing (2026-12-15). `if-no-files-found: error` makes such an empty run fail loudly.
- **Do not use `graalvm/setup-graalvm` with `java-version: '25'` for this:** it installs Oracle GraalVM 25.0.x, the LTS line (2026-12-15: 25.0.4), which this guide never uses. A library built with it died on every command (picocli's reflective lookup of the version provider was not registered there). The workflow above downloads 25.4 from Oracle, caches it, and fails if `native-image --version` reports anything older. For a JavaFX app check the StaticFX pairing too (guide javafx).
- A public repository's runner minutes are free; a private repository's count against the organisation's monthly quota: check it before dispatching.
- `-O2` on a runner took about 3 minutes for a large app's build step (2026-12-02); the job adds GraalVM setup and the upload.

## A native job, in general

- `graalvm/setup-graalvm` with `distribution: graalvm`, `java-version: '25'`, Maven cache; `ilammy/msvc-dev-cmd` on Windows; then `mvn -B -ntp -Pnative -DskipTests package`.
- Test what was built on a profile nothing has installed into: run its commands with a scratch home, install it, uninstall it.
- Check the organisation's Actions minutes before adding or re-running a heavy job.
