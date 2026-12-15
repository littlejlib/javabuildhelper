# Reachability metadata: exact mode, the annotations, FFM

Checked 2026-10-30 against Oracle GraalVM 25.4.4.1.1 on Windows x64; every snippet was built and run in a trial.

Sources: https://github.com/HebiRobotics/reachability-annotations (README and `BEST_PRACTICES.md`, Apache-2.0; `us.hebi.graalvm:reachability-annotations` and `reachability-processor` `1.0.0-RC5`, newest on Central on 2026-10-30; `BEST_PRACTICES.md` is written for an agent to follow). https://www.graalvm.org/jdk25/reference-manual/native-image/metadata/ (the `reachability-metadata.json` format, conditions, `--exact-reachability-metadata`, the `foreign` section). Keep a local clone of the first and read `BEST_PRACTICES.md` there.

## The rule

Only annotate what native-image cannot work out itself: a class or member looked up by a string that is not a constant (`Class.forName(name)`, `getMethod`, JNI `FindClass`), and a resource or bundle loaded by a computed name. `new Foo()`, `Foo.class` and reflective calls whose arguments are constants in the same method need nothing; an annotation on those only grows the image.

## The loop (no tracing agent needed to start)

1. Build with `--exact-reachability-metadata`. A lookup without metadata then fails with a `Missing*RegistrationError` naming the entry, instead of behaving as if the class or resource did not exist.
2. Run every code path (every command, view, dialog, plugin name). `-XX:MissingRegistrationReportingMode=Warn` on the run lists all gaps in one go instead of dying on the first.
3. For each error, ONE annotation on the class that PERFORMS the lookup (list below). Prefer `classes = X.class` over `classNames` (compile-checked); `memberAccess` as small as the follow-up call needs.
4. Rebuild, then READ the generated JSON. Treat `Skipping invalid pattern` and similar build warnings as errors: invalid entries are dropped without failing the build.
5. Run again. A build that succeeds proves nothing; only the run does.

The tracing agent (`java -agentlib:native-image-agent=config-output-dir=<dir> -jar app.jar`, on GraalVM's `java`) is a candidate finder: it lists accesses that really happened. Use its output as findings, not as the shipped file: it holds JDK internals, misses paths that did not run, and goes stale.

An app that needs a login or a device session (a messenger linked to a phone) can feed the agent without a second login (2026-12-15): stop its jr launcher, copy the shaded jar somewhere else (a later build would replace the one in `target`), and run that copy on GraalVM's `javaw` with `-agentlib:native-image-agent=config-merge-dir=<dir>,config-write-period-secs=120,config-write-initial-delay-secs=60` plus the app's own vmArgs and the same user home. The app keeps its device and session, and the periodic write keeps the findings even when the process is killed rather than exited. This is the local step before a runner builds the library (guide ci).

## pom

```xml
<dependency>
  <groupId>us.hebi.graalvm</groupId>
  <artifactId>reachability-annotations</artifactId>
  <version>1.0.0-RC5</version>
  <scope>provided</scope>
</dependency>

<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-compiler-plugin</artifactId>
  <configuration>
    <annotationProcessorPaths>
      <path>
        <groupId>us.hebi.graalvm</groupId>
        <artifactId>reachability-processor</artifactId>
        <version>1.0.0-RC5</version>
      </path>
    </annotationProcessorPaths>
    <compilerArgs>
      <arg>-Aproject=${project.groupId}/${project.artifactId}</arg>
      <arg>-Areachability.outputFormat=1.0.0</arg>
    </compilerArgs>
  </configuration>
</plugin>
```

- Since JDK 23 javac does not run processors found only on the class path: `annotationProcessorPaths` is required (or `<proc>full</proc>`).
- Set `outputFormat` explicitly. `1.0.0` (default) writes `reflect-config.json` and `resource-config.json` with `typeReachable` conditions. `1.2.0` writes the combined `reachability-metadata.json` with `typeReached` (needs the class INITIALISED, which can break a lookup that runs before initialisation) and supports globs. Delete `target/classes/META-INF/native-image/reachability-generated` before switching: old files are not removed.
- Output: `META-INF/native-image/reachability-generated/<project>/`, picked up from the class path with no further configuration.

## Recipe 1: class, resource and bundle looked up by computed name

`Class.forName("pkg.plugins." + name).getDeclaredConstructor().newInstance()`, `getResourceAsStream("/templates/" + name + ".txt")`, `ResourceBundle.getBundle("pkg." + name)`, built with no annotation in exact mode, die with the entry to add:

```
MissingReflectionRegistrationError: Cannot reflectively access the class 'trial.reflect.plugins.Hello'. ... { "type": "trial.reflect.plugins.Hello" }
MissingResourceRegistrationError: Cannot access resource from module 'null' at path 'templates/hello.txt'. ... { "glob": "templates/hello.txt" }
MissingResourceRegistrationError: Cannot access resource bundle with name 'trial.reflect.messages'. ... { "bundle": "trial.reflect.messages" }
```

One annotation on the class that does the lookups (the plugin classes are referenced nowhere else, so without registration they are not even in the image):

```java
@Reachable(
    classes = {Hello.class, Bye.class},
    memberAccess = ALL_DECLARED_CONSTRUCTORS,          // static import of MemberAccess
    resources = "/templates/*.txt",                    // leading / = class path root
    bundles = "messages")                              // relative to the annotated class's package
public class Main { ... }
```

Imports: `us.hebi.graalvm.reachability.annotations.Reachable` and `MemberAccess`. After rebuilding, all paths work (about 9.7 MiB, about a minute at `-Ob`).

Which annotation (from `BEST_PRACTICES.md`; on the class that DOES the lookup, not on the target, unless Java code already reaches the target):

- a class with native methods that look up its own fields: `@Reachable(jniAccessible = true)` on that class;
- classes a native library finds with `FindClass`: `@Reachable(jniAccessible = true, classes = {...})` on the Java class that loads the library (a condition on a class no Java code references never fires);
- one method or field looked up by name: `@ReachableMember`;
- a class instantiated from a string (a skin, a plugin): `@Reachable(condition = Control.class, memberAccess = ALL_PUBLIC_CONSTRUCTORS)` on that class;
- third-party libraries you do not control: one holder class with one repeatable `@Reachable` per library, conditioned on a type that shows the library is used;
- JavaFX views: `@ReachableFxView` or `@ReachableFxResources` (recipe 2).

Specifying any of `classes`, `classNames`, `resources`, `bundles`, `proxies` means the annotated class itself is no longer registered; add it to `classes` if it needs metadata too. `condition = Object.class` makes an entry unconditional.

## Recipe 2: a JavaFX FXML view

`@ReachableFxView` on the class that loads the FXML parses the view's `.fxml`, `.css` and localised `.properties` and generates the metadata for the controller, its `@FXML` members and the node types the FXML names. Naming: `GreetingView.java` pairs with `greeting.fxml`, `greeting.css`, `greeting*.properties` (lower-cased view name, same package folder in resources).

```java
@ReachableFxView
public class GreetingView {
    public static Parent load() throws IOException {
        return FXMLLoader.load(GreetingView.class.getResource("greeting.fxml"));
    }
}
```

- The generated resource entries include `greeting.bss`: JavaFX probes for a pre-compiled `.bss` beside every stylesheet, and in exact mode that probe is an error even though the file does not exist. The Fx annotations add the `.bss` names and the `@2x` to `@4x` image names; `@Reachable(resources = ...)` does not. Register stylesheets and images used from Java through the Fx annotations too.
- Explicit FXML imports (`<?import javafx.scene.layout.VBox?>`); wildcards make the loader probe the wrong package first, which is fatal in exact mode (guide traps).
- Compiling a controller with `@FXML` needs `org.openjfx:javafx-fxml`.
- Several views: `@ReachableFxResources({"/views/*.fxml", "styles/*.css"})` (a leading `/` is the class path root, otherwise relative to the annotated class).

## Not covered by the annotations: FFM

A program that calls `Linker.nativeLinker().downcallHandle(...)` builds and runs until the first downcall, then dies:

```
MissingForeignRegistrationError: Cannot perform downcall with leaf type (long,long)int. To allow this operation, add the following to the 'foreign' section of 'reachability-metadata.json' and rebuild the native image:
  "downcalls": [ { "returnType": "jint", "parameterTypes": [ "void*" ] } ]
```

Write it by hand, one descriptor per distinct signature (`jint f(void*)` and `jint f()` are two; the error names only the first that failed, so register every signature the code and its libraries use), at `src/main/resources/META-INF/native-image/<groupId>/<artifactId>/reachability-metadata.json`:

```json
{
  "foreign": {
    "downcalls": [
      { "returnType": "jint", "parameterTypes": ["void*"] },
      { "returnType": "jint", "parameterTypes": [] }
    ]
  }
}
```

Upcalls use `upcalls` (and `directUpcalls` with `class` and `method`). Pass `--enable-native-access=ALL-UNNAMED` as a build argument.

## More traps

- The community metadata repository (`metadataRepository`) ships ready-made metadata for popular third-party libraries and is used automatically unless disabled. Disable it to prove your own metadata; leave it enabled for a project with many third-party reflective libraries, and say so in the pom.
- A lookup MEANT to fail (an optional class, a probed file) is still reported by exact mode, and `catch (ClassNotFoundException)` does not catch it: register such probes by exact name.
- Bundle names are compared exactly as passed: `pkg.messages` does not cover `getBundle("pkg/messages")`.
- Resource URLs are not percent-encoded in a native image: no spaces in resource names.
