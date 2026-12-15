# A jr app whose repository is private

STATUS 2026-12-15: the convention is decided. jr's part (fetching from a private GitHub release with a token) is planned in jr and NOT built yet. Until it ships, follow "Until jr ships it" below. Never write a new updater of your own.

## The convention

1. **Two repositories.** The source lives in one private repository. Releases go into a second private repository that holds only builds, never source. One releases repository can serve several apps of the same owner. Reason: GitHub has no permission narrower than "Contents: read" for release files, and that permission also reads source and history. Put the releases somewhere with no source and the token can read only what its holder already has.
2. **One narrow token.** A fine-grained token, read-only (Contents: read), on the releases repository only, never on the source repository.
3. **The token sits in the exe's jr config, in plain.** jr-maven-plugin puts it there at build time, reading it from a vault or a file outside the repository: never from the source tree, never into the jar. Do not scramble it: anyone holding the exe can extract any token jr itself can decode. Whoever holds the exe already holds what the token reads, so nothing extra is exposed.
4. **jr does the fetching**, exactly as for a public app: first-run download of the jar or native library, the update file, `-Xjr:update`, channels, the SHA-256 check. Only the addresses differ (a GitHub form that names the private repository). jr reads the file through the GitHub API with the token, and follows the redirect to GitHub's storage WITHOUT the token. It never sends the token to any other host.
5. **The app's `update` command is jr-apputils' `Updater`**, which runs `-Xjr:update`. No app carries download, checksum or swap code of its own.
6. **Plan for a token that stops working.** Anyone who finds a GitHub token can submit it to GitHub, which revokes it. An expired token does the same: every installed copy stops updating, and no update can reach it to fix that. So:
   - use a token with no expiry (an organisation's owner can lift the default 366-day maximum), or release a new token well before the old one expires;
   - make sure jr's message on refused access says where to get a fresh exe;
   - keep that place working (wherever the first install came from).

## What jr offers today, and what is planned

- **Today:** jr, jr-maven-plugin and jr-apputils have no authentication. jr's downloads, its update check and its self-update are plain HTTPS without credentials. The only private-app feature is a launcher that runs the jar beside it (`source=path`), with nothing downloaded.
- **Planned (jr):** private GitHub release sources with the token from the exe's config, the redirect followed without the token, and a plain message on 401, 403 or 404. That includes masking the token wherever jr prints its config (doctor output, logs, error messages), and passing it to curl on macOS and Linux through stdin, never on the command line.
- **Not planned:** Maven coordinates from a private repository, a server in front of the releases, any per-app updater.

## Until jr ships it

- **An app that already has its own private-release updater keeps it, unchanged.** It moves to the convention when jr's part exists. Do not "improve" it in the meantime.
- **A new private app is installed and updated by hand** (or waits). Do not copy an existing updater into it: the copies already differ from each other, and every copy is one more to remove.
- `javabuildhelper check` reports the old pattern so it is found when an app moves over: an app's own GitHub API download code, a token file or class in the source tree, and a token in clear anywhere under `src`.

## Rules that hold either way

- **Never** in a public repository, a log, a command line or a release script. Read the token from the vault or a file outside the repository at build time, and scan the history before every push.
- **The jr config file the plugin keeps beside the exe for review (`<name>.jrc.json`) holds the token.** Never commit it, never put it in a release folder.
- **A clean checkout must still build** without the token. The build then simply has no private source, so a new machine or a CI run does not need the secret.
- **A development build must not update itself:** a dev build with a lower version "updates" itself to the last release. Do not run `update` from a dev build, and keep background update checks to a notice.
- **Releasing into an empty releases repository fails** ("Repository is empty", HTTP 422) until it has a first commit.
- **Verify a release by downloading it** with the same token an installed copy uses.
