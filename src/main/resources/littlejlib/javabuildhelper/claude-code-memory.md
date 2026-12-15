# javabuildhelper: building, shipping and updating Java apps that run through jr

`javabuildhelper` is on PATH (written by `javabuildhelper install`; `javabuildhelper claude --remove` takes this out). Before you package, build a native library for, release or update any Java app that runs through jr, and before you touch a native Maven profile, a `jr_main` entry, a release script, an update path or a GitHub Actions build, run `javabuildhelper` with no arguments and follow what it prints; `javabuildhelper guide <topic>` gives the depth. Where older notes on these topics disagree with it, follow the tool. A machine's private notes, if configured, are printed after every topic.

- `javabuildhelper check [dir]` before and after changing a project's build: exit 1 means a rule is broken.
- `javabuildhelper build [--quick]` instead of a hand-written build script or a global GRAALVM_HOME. When this machine cannot build (too little RAM, no toolchain), build the library on a GitHub runner: `javabuildhelper guide ci` has the workflow and the three commands; never just wait for memory.
- `javabuildhelper measure <exe> [args]` for every timing you report: against this machine's floor.
- `javabuildhelper learned "<what happened, the fix>"` whenever something cost you time, so the next session does not rediscover it; `javabuildhelper journal` shows what was recorded.
- `javabuildhelper update` keeps the tool, and with it the guide, current.
