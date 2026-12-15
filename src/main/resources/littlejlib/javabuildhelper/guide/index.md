javabuildhelper - how to build, ship and update a Java app that runs through jr: as a jar, or as a GraalVM native library that jr runs in its own process. This page is for the coding agent. Read it before you touch a native profile, a jr_main entry, a release or an update path. `javabuildhelper guide <topic>` prints a topic; every verb takes --help.

INSTEAD OF - if you were about to do what is on the left, do what is on the right
  write a build-native.cmd, or set GRAALVM_HOME     javabuildhelper build [dir]     GraalVM and MSVC for that one process, one build at a time
  mvn -Pnative package in an app that is running   javabuildhelper check [dir]     a native profile without its own output name overwrites the jar the live launcher runs
  ship or install the exe native-image produced    never: a shared library run by a jr launcher (guide convert)
  <mainClass> in native-maven-plugin               <sharedLibrary>true</sharedLibrary> plus a jr_main entry (guide entry)
  copy a JrEntry class from another app            guide entry (the canonical one; the copies have drifted)
  pass -Xmx or -D when the app restarts itself     inside a jr-hosted library every argument reaches main; the heap is -R:MaxHeapSize at build time
  time it once, or quote ms without context        javabuildhelper measure <exe> [args]   best, average, worst and this machine's floor
  read a Missing*RegistrationError and guess       guide metadata (exact mode, one annotation where the lookup happens)
  hand-write an update file or a release script    guide release
  put a token in a release script or in the jar    guide private-repos
  write an updater for a private GitHub release    guide private-repos: jr fetches it (planned); never a per-app updater
  wait for RAM, or ask the user to close apps      build the library on a GitHub runner: guide ci ("When this machine cannot build")
  start a GitHub Actions run to build for here     guide ci: build here; Actions only for a clean-machine proof or a release
  search old notes for how it was done             this tool: the old notes point here now

HARD RULES
  1. Never ship a standalone native-image exe. Build a shared library (--shared) and let a jr launcher run it: small download, self-update, the app's own name and icon.
  2. Every jr app runs with jvmMode dll (the JVM, or the native library, inside the launcher's own process).
  3. Always --exact-reachability-metadata, and run every code path: a green native build proves nothing.
  4. Never set GraalVM or MSVC variables globally. One native build at a time; the builder takes up to 85% of RAM.
  5. A timing without this machine's floor is not a result.
  6. What you learn goes back: javabuildhelper learned "<what happened, the fix>". The next agent must not rediscover it.

VERBS (each takes --help)
  guide <topic>        a topic below, then this machine's notes
  check [dir]          a project against the convention; exit 1 when a RULE is broken, --json for scripts
  env                  GraalVM (25.4 or newer, found by its release file) and the C toolchain of this OS
  build [--quick]      the project's native library, one build at a time, toolchain set for that process only
  measure <exe> ...    best, average, worst against this machine's floor
  learned "<text>"     record a trap and its fix; journal --learned lists those not yet in the guide
  journal              every build, measure, check, crash and learning recorded on this machine
  install, update      put this tool on PATH, move it (and this guide) to the newest release
  claude               make Claude Code run this tool first (install does it; --remove undoes it)

TOPICS (javabuildhelper guide <topic>)
  decide       whether a native library is worth it for this app: cost against gain
  convert      make an app a jr launcher plus a GraalVM library, end to end, in order
  entry        the jr_main contract: arguments, exit code, threads, properties, the canonical entry class
  pom          the native, jrnative and jrexe profiles, line by line
  env          GraalVM 25.4 or newer and the C toolchain (MSVC, gcc, clang), per process
  metadata     reachability metadata: exact mode, annotations, FFM, resources
  javafx       JavaFX in a native library (StaticFX)
  test         testing every path, the local download loop, GUI self-tests
  measure      start time and size, against the machine's floor
  traps        everything that cost time once, in one list
  jrapps       jr apps: packaging, install, update, uninstall, channels
  release      releasing a jr app: jar, exe, library zip, update file
  macos        jr apps on macOS and the Mac runner
  private-repos  releasing and updating an app whose repository is private
  ci           native builds and GitHub Actions

MACHINE NOTES
  After any topic, the machine's own notes are printed (the files named in ~/littlejlib/javabuildhelper/settings.toml, key guide.local). They hold what is private to one machine: folders, accounts, which apps exist.
