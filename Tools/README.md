# Tools

Minimal toolchain for `build.sh build`. Put these files here:

| File | What it is |
|---|---|
| `cldcapi11.jar` | CLDC 1.1 API stub (e.g. from MicroEmulator `lib/`) |
| `midpapi20.jar` | MIDP 2.0 API stub (e.g. from MicroEmulator `lib/`) |
| `proguard.jar` | ProGuard 7.x with `-microedition` support (`lib/proguard.jar` from the release zip) |

Optional: `jdk8/` — a JDK 8 (`Tools/jdk8/bin/javac`, `java`, `jar`). It is used when `JAVA_HOME` is not set; if it is missing, the system JDK 8 is used. The folder is git-ignored.

`build.sh test` does not need the three jars.
