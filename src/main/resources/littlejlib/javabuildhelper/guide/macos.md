# jr apps on macOS

Checked with jr 1.6.1, jr-maven-plugin 1.9.0 and jr-apputils 1.2 (all released 2026-12-08). Public reference: jr `docs/macos.md` and `docs/apps.md`, the plugin README "macOS". jr runs the JAR on macOS (native libraries are Windows only so far), inside the app's own process (`jvm=dll` is jr's default there).

## The procedure, in order

1. **Decide what each program is.** A GUI app is a real `.app` in `~/Applications` plus a link in `~/.local/bin`. A CLI is a bare binary in `~/.local/bin`; never run `Install` or `-Xjr:install` on it (it would make an `.app`). A GUI app's `install` fetches the CLI of the same release and checks it against `SHA256SUMS`.
2. **Build setup.** jr-maven-plugin 1.9.0 or later (older ones install an app that fails `codesign --verify` and loses its identity through the command link). One Maven profile per platform (JavaFX classifier, `jr.platforms=macos`, `jr.macosArchitecture=arm64`, its own jar name), update files merged with `-Djr.updateMergeFrom`. `jvmMode` dll, `macosDisplayName`, `macosIcon` (a 512 px PNG), `macosPermissions` (for example microphone); the bundle id is `appId` with `:` as `.`; no `LSUIElement` for an app with windows. Mac binaries cross-build on Windows, so the Mac runner is only the test.
3. **App code.** `install` calls `Install.app(name).displayName(..).run()`, first moving aside an old script at `~/.local/bin/<name>` (jr will not link over a file); `update` uses `Updater`; offer `uninstall`; a LaunchAgent points at the binary inside the bundle; window texts say "Mac", not "PC".
4. **Test on a GitHub macOS runner before any Mac release:** `plutil`, `codesign --verify --strict` after install and after update, `lsappinfo list`, screenshots, `open <app>`, an update from one test version to the next, uninstall. Then a hand-driven session on a runner (a remote shell into the runner's desktop): a scripted run alone is not enough.
5. **"The job was not acquired by Runner of type hosted"** is GitHub capacity on `macos-latest` (seen repeatedly, 15 minutes per attempt): set `runs-on: macos-15` (also Apple silicon) and dispatch again.
6. **Release assets:** the jr binaries `<name>-macos-arm64` (and `-x86_64` when built), jars, `SHA256SUMS`. Never an archive or a script. Install line: `curl -fLo /tmp/<name> <release>/<name>-macos-arm64 && chmod +x /tmp/<name> && /tmp/<name> install`. Download to `/tmp`, not `~`: a binary saved as `~/<name>` can collide with the app's own `~/<name>` settings folder.
7. **Release notes** say it is tested on a runner only, and list what needs a person at a Mac: permission prompts, the Finder and Launchpad icon, double-click, Gatekeeper on a browser download, start after a real login, permissions surviving an update (the signature is ad hoc and changes each version), window focus.

## Decisions behind it

- No Apple Developer ID: apps stay ad hoc signed and are installed with curl, which sets no quarantine flag.
- Mac testing is on Apple silicon; Intel binaries are built and have run under Rosetta only.
- A runner proves behaviour, not looks: the Dock tile, the Finder icon and double-click still need a person at a Mac.
- When copying sources to a Mac from a Windows checkout, convert to LF: CRLF breaks shell scripts there.
