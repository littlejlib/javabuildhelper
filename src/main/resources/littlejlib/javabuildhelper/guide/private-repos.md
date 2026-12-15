# A jr app whose repository is private

STATUS 2026-12-15: the convention is being decided. Until it is, follow the facts and the rules below, and do not invent a new mechanism per app.

## Facts (checked 2026-12-15)

- **jr, jr-maven-plugin and jr-apputils have no authentication.** jr's update check, its self-update, a jar `url` source and a native-library `url` are plain unauthenticated HTTPS; jr's `docs/platforms.md` lists "a jar from a private Maven repository" as not done. A launcher cannot fetch anything from a private GitHub release by itself.
- So the apps that do it today carry their own updater: they read a release's assets through the GitHub API with a bearer token (`GET /repos/<owner>/<repo>/releases/latest`, then the asset's API url with `Accept: application/octet-stream` and redirects off; the 3xx `Location` is a signed storage URL that must be fetched WITHOUT the Authorization header), check a SHA-256 against their own update file, and swap the jar (and sometimes the launcher) themselves.
- The launcher's only part in that today is running the jar that sits beside it (a relative jar path, nothing downloaded).
- Two such updaters exist, copied from each other, and they already differ (one swaps only the jar and never its launcher, so a change to the launcher's JVM options never reaches installed copies).

## Rules that hold whatever the convention becomes

- **A token baked into a distributed jar or exe is readable by anyone who has the file.** XOR or any other encoding that the app itself can undo is obfuscation, not protection. Decide on purpose what that token may read.
- **Least scope:** a fine-grained token, read-only, one repository. A fine-grained token cannot be limited to release assets, so a token on the SOURCE repository exposes the whole source and its history: release into a separate assets-only repository instead.
- **An expiry, and a rotation plan that does not depend on the old token still working.** A rotation reaches installed copies only through an update, which the dead token can no longer fetch: copies stuck on an old version with a dead token have happened.
- **Never** in a public repository, a log, a command line or a release script. Feed it on stdin to whatever writes it; keep it in a gitignored file the build reads; check the built jar does not contain it in clear text; scan the history before every push.
- **A clean checkout must still build** without the token (the app then simply has no updater), so a new machine or a CI run does not need the secret.
- **Development builds must not update themselves:** a dev build with a lower version "updates" itself to the last release. Give the app a `--no-update` switch and use it while developing.
- **Releasing into an empty assets repository fails** ("Repository is empty", HTTP 422) until it has a first commit.
- **Verify a release by downloading it** with the same credential an installed copy uses.

## What is being decided

Whether jr learns authenticated private sources, or one shared private-repo updater replaces the per-app copies, or private apps move to a distribution that needs no credential on the client (a small server that holds the credential and hands out short-lived download links). This topic will carry the decision and the worked example once it is made.
