# minecraft-server-gradle-plugin

[![Pre Merge Checks](https://github.com/sya-ri/minecraft-server-gradle-plugin/actions/workflows/pre-merge.yaml/badge.svg)](https://github.com/sya-ri/minecraft-server-gradle-plugin/actions/workflows/pre-merge.yaml)
[![License](https://img.shields.io/github/license/sya-ri/minecraft-server-gradle-plugin.svg)](LICENSE)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/dev.s7a.gradle.minecraft.server?label=Gradle%20Plugin%20Portal)](https://plugins.gradle.org/plugin/dev.s7a.gradle.minecraft.server)

Run a Minecraft server from Gradle. The launch task can [download a server JAR or use a local copy](#choose-a-server-jar). You can also [test a plugin on multiple Paper versions](#test-a-plugin-on-multiple-paper-versions), each with its own world.

## Run Paper

Run Gradle with [Java 25 for Paper 26.3](https://docs.papermc.io/paper/getting-started/#requirements). The plugin has no default launch task. Register one per server using either Kotlin or Groovy.

### Kotlin DSL

Add this to `build.gradle.kts`.

```kotlin
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask.JarUrl

plugins {
    id("dev.s7a.gradle.minecraft.server") version "4.0.2"
}

tasks.register<LaunchMinecraftServerTask>("launchMinecraftServer") {
    jarUrl.set(JarUrl.Paper("26.3"))
}
```

### Groovy DSL

In `build.gradle`, use `@Companion` to call the Kotlin factory and pass the download type explicitly.

```groovy
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask.JarUrl

plugins {
    id 'dev.s7a.gradle.minecraft.server' version '4.0.2'
}

tasks.register('launchMinecraftServer', LaunchMinecraftServerTask) {
    jarUrl.set(JarUrl.@Companion.Paper('26.3', 'server:default'))
}
```

### Start the server

Check that `launchMinecraftServer` appears under **Minecraft tasks**, then run it. The launch task reads the Gradle project at execution time, so disable the configuration cache for that command.

```sh
./gradlew tasks --group minecraft
./gradlew --no-configuration-cache launchMinecraftServer
```

On the first run, Paper writes `build/MinecraftServer/eula.txt` and stops. Read the [Minecraft EULA](https://www.minecraft.net/en-us/eula). If you agree, change `eula=false` to `eula=true` in that file and repeat the launch command.

When Paper prints `Done`, join at `localhost`. Type `stop` in the console to save the world and shut down.

**Gradle's `clean` task deletes worlds under `build/`.** To keep them, [set a server directory outside `build/`](#keep-a-world-across-clean-builds).

## Test a plugin on multiple Paper versions

This example copies your plugin into a separate server directory for each version. Your `jar` task must include the plugin classes and either `plugin.yml` or `paper-plugin.yml`. In `build.gradle.kts`, merge the plugin declarations into your existing `plugins` block and keep your dependencies.

```kotlin
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask.JarUrl

plugins {
    java
    id("dev.s7a.gradle.minecraft.server") version "4.0.2"
}

listOf("26.2", "26.3").forEach { version ->
    val suffix = version.replace('.', '_')
    val serverDir = layout.buildDirectory.dir("paper/$version")
    val stagePlugin = tasks.register<Copy>("stagePlugin$suffix") {
        from(tasks.jar)
        into(serverDir.map { it.dir("plugins") })
        rename { "test-plugin.jar" }
    }

    tasks.register<LaunchMinecraftServerTask>("testPlugin$suffix") {
        dependsOn(stagePlugin)
        jarUrl.set(JarUrl.Paper(version))
        serverDirectory.set(serverDir.map { it.asFile.absolutePath })
    }
}
```

The fixed name `test-plugin.jar` lets each build replace the previous copy. If you package dependencies with `shadowJar`, use `from(tasks.named("shadowJar"))` in place of `from(tasks.jar)`.

1. Run `./gradlew stagePlugin26_2` to check the copy. Look for `build/paper/26.2/plugins/test-plugin.jar`.
2. Run `./gradlew --no-configuration-cache testPlugin26_2` to build, copy and start Paper. Follow the [first launch steps](#start-the-server) in `build/paper/26.2/`. Enter `plugins` in the server console to check that your plugin is enabled.
3. Type `stop` before running `./gradlew --no-configuration-cache testPlugin26_3`. Both servers use the same port by default. Each has its own `eula.txt`.

To test just one version, keep only that version in the list.

## Choose a server JAR

Pass one of these values to `jarUrl.set(...)` in the launch task.

| Source | Kotlin value |
| --- | --- |
| Paper | `JarUrl.Paper("26.3")` |
| Folia | `JarUrl.Folia("26.3")` |
| Velocity | `JarUrl.Velocity("4.4.1")` |
| Fabric | `JarUrl.Fabric("26.4.1")` |
| Local file | `JarUrl.LocalFile(file("servers/spigot.jar"))` |

Paper, Folia and Velocity use the highest build number for the requested version and the `server:default` download. Fabric selects a stable loader unless you pass a loader version as the second argument.

To pin a build, pass a local `File` or `Path` to `LocalFile` or use `JarUrl { url }` with a direct HTTPS download URL.

`JarUrl.Waterfall` is deprecated. Mohist retired the API that `JarUrl.Mohist` uses, so use `LocalFile` with a Mohist JAR for your Forge version.

## Task options

| Property | Default | Purpose |
| --- | --- | --- |
| `jarUrl` | Required | Selects the server JAR. |
| `jarName` | `server.jar` | Names the copy in the server directory. |
| `serverDirectory` | `build/MinecraftServer` | Sets the working directory for the server and its data. Use an absolute path. |
| `jvmArgument` | `[]` | Passes JVM options before `-jar`. |
| `serverArgument` | `[]` | Passes server arguments after the JAR path. |
| `nogui` | `true` | Appends `nogui`. Set to `false` for software that does not accept it. |
| `agreeEula` | `false` | Set to `true` to write `eula=true` only if you agree to the [Minecraft EULA](https://www.minecraft.net/en-us/eula). |

If Gradle reports `Option 'jarUrl' cannot be cast`, set the options in the build script and put the launch task last on the command line. To list the tasks, use `./gradlew tasks --group minecraft`. On Gradle 9.8, `help --task` also triggers this error for launch tasks.

### Keep a world across clean builds

Put a local Spigot JAR in `servers/spigot.jar` and add this task to the [Kotlin build](#kotlin-dsl).

```kotlin
val localJar = layout.projectDirectory.file("servers/spigot.jar").asFile
val dataDir = layout.projectDirectory.dir("run/spigot").asFile

tasks.register<LaunchMinecraftServerTask>("runSpigot") {
    jarUrl.set(JarUrl.LocalFile(localJar))
    serverDirectory.set(dataDir.absolutePath)
    jvmArgument.add("-Xmx2G")
}
```

Run `./gradlew --no-configuration-cache runSpigot`. The task copies the JAR to `run/spigot/server.jar` and starts Java with a 2 GiB heap limit. Keep `run/` out of version control.

### Refresh a cached JAR

The task reuses `server.jar` when the resolved URL matches the one in `server.jar.txt`. Replacing a local file at the same path leaves the cached copy unchanged. Switching local paths can also fail if the destination already exists.

Stop the server and move the cached JAR out of the server directory. The next launch copies or downloads it again. Keep the original JAR outside the server directory.

## Check changes to the Gradle plugin

Run `./gradlew preMerge` with JDK 21 for Detekt. The example also needs JDK 25 to compile against the Paper API. If Gradle cannot find that installation, set `JDK25` to its home directory.
