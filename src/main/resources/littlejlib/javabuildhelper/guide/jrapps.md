# jr apps: packaging, install, update, uninstall, channels

jr's own reference is its `docs/apps.md` (who does what, the app's `install` and `update`, `-Xjr:batch`, channels, `jvm=dll`), `docs/macos.md` and the jr-maven-plugin README. This topic is the convention on top of them. Checked 2026-12-15.

## The pieces

- **jr** (`jarrunner/jr`): the launcher. Runs the app's jar on a JVM inside its own process, or the app's GraalVM library; checks what it runs; self-update (`-Xjr:update-check`, `-Xjr:update`) from the update file named in its baked config. A version `X.Y.Z-label` is a pre-release and never becomes latest.
- **jr-maven-plugin** (`io.github.jarrunner:jr-maven-plugin`): bakes the launcher (config, icon, version), checks the settings while the build runs, writes the release files (launchers, jar, library zip, update file, `SHA256SUMS`). Use 1.9.0 or later (older ones make a macOS app that fails `codesign --verify`), 1.10.0 or later for Linux outputs. It bundles the jr binaries of one jr release, each pinned by SHA-256.
- **jr-apputils** (`io.github.jarrunner:jr-apputils`, package `jarrunner.jr.apputils`, 1.2 or later: 1.0 could not install on a fresh Windows profile): `JrApp` (what jr told the app), `Updater` (asks jr to update; `checkAtMostEvery`, `inBackground`, `notice`), `Install`, `Places`. The app's own `install`, `update` and `uninstall` commands call it.

## Rules

- **Every app ships through jr, GraalVM ones too.** Never a standalone native-image exe: GraalVM is for start time and RAM, jr for the update path and the download (a launcher of about 600 KB; a compressed library of a few MB to tens of MB, fetched once).
- **A jr app is shipped as its executable and nothing else.** No zip, tarball, installer or install script, on any platform. The download is the one jr executable (`<name>.exe`, `<name>-macos-arm64`), which installs itself (`<binary> install`) and updates itself. Before a release, check the assets against jr's `docs/apps.md` and against an app that does it right; an app's own older release steps are not the convention.
- **`jvmMode` dll in every app, on Windows too.** One process with the app's own name in Task Manager, no child `java.exe`. jr's default is dll only on macOS, so a pom that leaves it out silently gets a child process on Windows. Check: the process is named after the app, not `java` or `javaw`.
- **A beta goes on the `beta` channel, never on `stable`.** A labelled version (`X.Y.Z-label`) is built with the beta channel and published as a GitHub pre-release. After publishing, check that a real copy of the current stable still says "Up to date ... (stable)".
- **The pom version stays numeric** where the jr binary is built from it (the exe's version resource needs `a.b.c.d`; a `-beta.1` version broke a jr build once).
- **Never test an install on a live copy the user depends on.** Install stops the running app and can migrate its layout. Test with a scratch home: `JAVA_TOOL_OPTIONS=-Duser.home=<scratch>` reaches a JVM-run jar; back up the real shortcuts and the raw user PATH first and compare PATH byte for byte afterwards.
- **An app whose jar carries one platform's natives** (JavaFX) builds one plugin run per platform: the Windows run, then one per Mac architecture with `-Djr.updateMergeFrom=<previous run's update file>`, gathered into one release.
- **Where the app keeps its own files** is its choice (`~/<org>/<app>` by our folder convention); "standard location" means where the program installs.

## Update files

- Every installed copy reads the update file named in its launcher (`updateUrl`): versions per channel, each release's executables with SHA-256 and addresses.
- Stable-only apps can keep it as a release asset (`releases/latest/download/<app>.update.json`). Apps with betas need an address that "latest" does not control (a site repository, or the repository's main branch).
- **Publish the update file only after the update path is tested, and soon after.** Until it lists the new version, a fresh install of that version is offered the older stable as "newer" and `update` takes it back.
- **GET every asset URL before publishing the update file.** GitHub has served an asset with HTTP 500 on its public URL while the API listed it; an update test caught it.
- Private repositories: guide private-repos.

## Releasing

guide release. macOS: guide macos.
