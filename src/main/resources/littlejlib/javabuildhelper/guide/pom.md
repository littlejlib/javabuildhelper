# The three profiles: native, jrnative, jrexe

Checked 2026-12-15 with native-maven-plugin 1.1.18, jr-maven-plugin 1.8.0 and 1.10.0 (new or changed apps pin 1.9.0 or later) and Oracle GraalVM 25.4.4.1.1. A plain `mvn package` must stay a plain jar build; each profile adds one thing.

- `native`: builds the GraalVM shared library (`target/<app>.dll`). Run through `javabuildhelper build`.
- `jrexe`: builds the jr launcher with the config baked in (jar, Java version, `jvmMode` dll, update address).
- `jrnative`: adds the library to that launcher. Used together with `jrexe`, never with `native`.

## native

```xml
<profile>
  <id>native</id>
  <properties>
    <native.plugin.version>1.1.18</native.plugin.version>
    <native.sdk.version>25.0.4.1.1</native.sdk.version>
    <native.optimization>2</native.optimization>
  </properties>
  <dependencies>
    <dependency>
      <groupId>org.graalvm.sdk</groupId>
      <artifactId>nativeimage</artifactId>
      <version>${native.sdk.version}</version>
      <scope>provided</scope>
    </dependency>
  </dependencies>
  <build>
    <finalName>${project.artifactId}-native</finalName>
    <plugins>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-shade-plugin</artifactId>
        <configuration><skip>true</skip></configuration>
      </plugin>
      <plugin>
        <groupId>org.codehaus.mojo</groupId>
        <artifactId>build-helper-maven-plugin</artifactId>
        <version>3.6.0</version>
        <executions><execution>
          <id>native-sources</id><phase>generate-sources</phase>
          <goals><goal>add-source</goal><goal>add-resource</goal></goals>
          <configuration>
            <sources><source>src/native/java</source></sources>
            <resources><resource><directory>src/native/resources</directory></resource></resources>
          </configuration>
        </execution></executions>
      </plugin>
      <plugin>
        <groupId>org.graalvm.buildtools</groupId>
        <artifactId>native-maven-plugin</artifactId>
        <version>${native.plugin.version}</version>
        <executions><execution>
          <id>build-native</id><phase>package</phase>
          <goals><goal>compile-no-fork</goal></goals>
        </execution></executions>
        <configuration>
          <imageName>acme</imageName>
          <sharedLibrary>true</sharedLibrary>
          <skipNativeTests>true</skipNativeTests>
          <metadataRepository><enabled>false</enabled></metadataRepository>
          <buildArgs>
            <buildArg>-O${native.optimization}</buildArg>
            <buildArg>--exact-reachability-metadata</buildArg>
            <buildArg>-H:+ReportExceptionStackTraces</buildArg>
            <buildArg>-march=compatibility</buildArg>
            <buildArg>--enable-native-access=ALL-UNNAMED</buildArg>
            <buildArg>-R:MaxHeapSize=512m</buildArg>
          </buildArgs>
        </configuration>
      </plugin>
    </plugins>
  </build>
</profile>
```

Line by line, why:

- `<finalName>${project.artifactId}-native</finalName>`: the profile skips shade, so the plain jar it leaves is thin; under the normal name it would overwrite the full jar a running launcher uses (guide traps). The other accepted way: the shade plugin writes the full jar to its own folder (`target/shade/<app>.jar`) and the launcher runs that one.
- `org.graalvm.sdk:nativeimage` `provided`: the `@CEntryPoint` classes compile against it; it is never on the jar's class path. An app that also writes substitutions (`@TargetClass`) needs `org.graalvm.nativeimage:svm` (`provided`) instead, which brings the SDK.
- `build-helper` `add-source src/native/java`: the entry classes (guide entry) exist only in this profile.
- `<sharedLibrary>true</sharedLibrary>` and no `<mainClass>`: a library with `jr_main`, never a standalone exe.
- `--exact-reachability-metadata`: lookups without metadata fail loudly with the entry to add (guide metadata).
- `<metadataRepository><enabled>false</enabled>`: no community metadata fetched; enable it only for a third-party reflective library and say why.
- `-R:MaxHeapSize=...`: the heap cap; runtime `-Xmx` does not reach a library.
- `-march=compatibility`: runs on older CPUs than the build machine's.
- `<fallback>`: do not add (removed in GraalVM 25.1).
- `-Dnative.optimization=b` on the command line while iterating (about half the build time); `2` to measure or ship.

JavaFX apps add StaticFX here (guide javafx). A substitution feature or resources only the image needs go in `src/native/java` and `src/native/resources`.

## jrexe

```xml
<profile>
  <id>jrexe</id>
  <activation><property><name>jrexe</name></property></activation>
  <build><plugins><plugin>
    <groupId>io.github.jarrunner</groupId>
    <artifactId>jr-maven-plugin</artifactId>
    <version>1.10.0</version>
    <configuration>
      <jvmMode>dll</jvmMode>
      <aot>true</aot>
      <javaVersion>25+</javaVersion>
      <jar>${project.build.directory}/shade/acme.jar</jar>
      <vmArgs><vmArg>-Xlog:aot*=off</vmArg><vmArg>-XX:+UseSerialGC</vmArg><vmArg>--enable-native-access=ALL-UNNAMED</vmArg></vmArgs>
      <jarUrl>https://github.com/acme/acme/releases/download/v${project.version}/acme.jar</jarUrl>
    </configuration>
    <executions><execution>
      <id>acme</id>
      <goals><goal>exe</goal></goals>
      <configuration>
        <name>acme</name>
        <appId>io.github.acme:acme</appId>
        <updateUrl>https://github.com/acme/acme/releases/latest/download/acme.update.json</updateUrl>
      </configuration>
    </execution></executions>
  </plugin></plugins></build>
</profile>
```

- `jvmMode` dll is the rule for every jr app: one process with the app's name, no child `java.exe` (jr's own default is dll only on macOS, so a pom that leaves it out gets a child process on Windows).
- The vmArgs apply only when jr runs the jar (the fallback); the library ignores them.
- `-Djr.source=path` (the default) makes a launcher that runs this build's jar (for this machine); `-Djr.source=url` a release launcher that downloads the jar.

## jrnative

```xml
<profile>
  <id>jrnative</id>
  <activation><property><name>jrnative</name></property></activation>
  <properties><jr.nativeDll>${project.basedir}/build/native/acme.dll</jr.nativeDll></properties>
  <build><plugins><plugin>
    <groupId>io.github.jarrunner</groupId>
    <artifactId>jr-maven-plugin</artifactId>
    <configuration>
      <nativeLibraries>
        <nativeLibrary>
          <platform>windows-x86_64</platform>
          <file>${jr.nativeDll}</file>
        </nativeLibrary>
      </nativeLibraries>
    </configuration>
  </plugin></plugins></build>
</profile>
```

- The plugin checks the library (exists, right machine type, exports `jr_main` and `graal_create_isolate`), zips it as `<name>-<platform>-<sha8>.dll.zip` and bakes the zip's SHA-256, the library's CRC32 and SHA-256 and its download address into the launcher. The address is a URL even for a local build (guide test, the local loop).
- `nativeVerify` (`-Djr.nativeVerify=`): `crc32` (default, checked at every launch), `sha256` or `none` (size only). For a launcher used only on this machine, `none` saves about 80 ms per launch on a 100 MB library.
- Native is per platform: a platform without an entry runs the jar.

## The commands

```
javabuildhelper build [--quick]                             the library (-O2, or -Ob with --quick), into build/native/
mvn -Djrexe -Djrnative -Djr.nativeVerify=none package        a launcher for this machine (runs build/native's library, the jar as fallback)
mvn -Djrexe -Djrnative -Djr.source=url package               a release launcher (guide release)
```
