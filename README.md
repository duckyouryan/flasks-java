# Flasks

[Русская версия](README.ru.md)

A liquid pouring puzzle for Java ME phones (CLDC 1.1 / MIDP 2.0).
**Goal:** sort the colors into the flasks.

## Controls

| Key | Action |
|---|---|
| `1`–`9` | select a flask / pour into it (pressing again cancels the selection) |
| `*` or left soft key | undo |
| `#` | add a reserve flask (on a timer) |
| right soft key | pause menu |

## Build

Requires JDK 8 and the files listed in [Tools/README.md](Tools/README.md).

```sh
./build.sh build  # build
./build.sh test   # run tests
./build.sh clean  # delete Dist and Cache
./build.sh help   # show help
```

`build` writes `Dist/flasks.jar` and `Dist/flasks.jad`.

The JDK is looked up in `JAVA_HOME`, then `Tools/jdk8`, then the system. Environment variables are passed through: `JAVA_HOME=/path/to/jdk8 ./build.sh build`.
