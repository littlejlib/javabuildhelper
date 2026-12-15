# Releasing a jr app

Checked 2026-12-15 against the release scripts of about twenty jr apps. There is no shared release tool yet: every app has its own script, and they have drifted. Read the app's script before running it; this topic is the common skeleton and the rules every release must keep.

## The common skeleton

1. The version from the pom (or a parameter).
2. Guards: a clean tree, HEAD pushed, the tag unused, the repository's visibility as expected.
3. Build: `mvn -Djrexe -Djr.source=url package` (plus `-Djrnative` with the library built for this commit: guide pom). Some scripts retry the build up to 4 times because GitHub or Central dropped downloads.
4. Other platforms: one build per platform, the folders gathered, `SHA256SUMS` rewritten.
5. Check every expected file exists and print the sizes. A dry run stops here.
6. Release notes to a file: the install lines for every platform, what changed, what is not tested (a runner-only Mac test says so).
7. `gh release create`: stable, or a pre-release for a labelled version.
8. Download every asset and verify its SHA-256.
9. Publish the update file (a release asset, a site repository, or the repository's own `update/` folder), after the update path is tested (guide jrapps).

## Where the scripts differ (know before you run one)

- **Dry run.** Some publish by default and hold back only with `-DryRun`; others publish only with `-Publish`. The riskiest difference: read the switch before running.
- **Verification** ranges from SHA-256 of every downloaded asset, to size only, to HTTP 200 only, to none.
- Some do not check that HEAD is pushed.
- Under Windows PowerShell 5.1 with `$ErrorActionPreference = 'Stop'`, a native command's stderr line aborts the script; each script fixed this its own way.
- The safest order seen: publish not-latest, verify every asset, then make it latest.

## Rules

- **Only the executables, the jar, the library zip, `SHA256SUMS` and the update file are release assets.** Never an archive or a script for the user to run (guide jrapps).
- **Build from the commit you tag.** Not from a working tree with other changes in it.
- **A library built anywhere else (a runner, another machine) is run here, through its launcher, on every verb, before it ships.** Checking its hashes proves only that the download is intact. Version 0.1.1 of a tool was released with a runner-built library that died on every command, because the runner had a different GraalVM (2026-12-15); it was pulled within minutes and fixed in the next release.
- **Verify by downloading**, not by listing: GitHub has served an asset with HTTP 500 while the API listed it.
- **Test the update path before the update file goes live:** an installed copy of the previous version updates to the new one, and a copy of the current stable on a beta release still says it is up to date.
- **A release run on GitHub Actions** is for building in a clean place or on another operating system; a release built here is fine when it is built from the tagged commit (guide ci).
- **Private repository:** guide private-repos; a token never goes into a script, a log or a command line.

## Where this is going

Folding the skeleton into Maven (a release profile; dry run as `verify`, publish as `deploy`; the version only in the pom; a separate build directory so a running app's `target` is never touched) and the publish step into a plugin is being worked out with jr-maven-plugin. Until it exists, the skeleton above is the convention.
