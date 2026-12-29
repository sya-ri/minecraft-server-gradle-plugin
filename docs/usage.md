# Running Minecraft servers with Gradle

## Use Groovy

Add this to `build.gradle`. Groovy uses `@Companion` to call the Kotlin factory and requires an explicit download type.

```groovy
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask.JarUrl

plugins {
    id 'dev.s7a.gradle.minecraft.server' version '4.0.2'
}

tasks.register('launchMinecraftServer', LaunchMinecraftServerTask) {
    jarUrl.set(JarUrl.@Companion.Paper('1.21.11', 'server:default'))
}
```

Run `./gradlew --no-configuration-cache launchMinecraftServer` with Java 21. When Paper stops to ask about the Minecraft EULA, follow the [first launch steps](../README.md#run-paper).

## Test a plugin on multiple Paper versions

Start with a project whose `jar` task packages your plugin classes and `plugin.yml` or `paper-plugin.yml`. In `build.gradle.kts`, merge the plugin declarations into your existing `plugins` block and keep your dependencies.

```kotlin
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask.JarUrl

plugins {
    java
    id("dev.s7a.gradle.minecraft.server") version "4.0.2"
}

listOf("1.21.8", "1.21.11").forEach { version ->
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

The copy task reads the output of `jar` and gives it a fixed name so that a version change replaces the previous copy. If you package dependencies with `shadowJar`, replace `from(tasks.jar)` with `from(tasks.named("shadowJar"))`.

1. To check the copy without starting Paper, run `./gradlew stagePlugin1_21_8`. Look for `build/paper/1.21.8/plugins/test-plugin.jar`.
2. Run `./gradlew --no-configuration-cache testPlugin1_21_8` with Java 21 to build, copy and start Paper. Follow the [EULA steps](../README.md#run-paper) in `build/paper/1.21.8/`. When Paper prints `Done`, enter `plugins` in the console and check that your plugin is enabled.
3. Type `stop` before running `./gradlew --no-configuration-cache testPlugin1_21_11`. The two servers use the same port by default. Each has its own world, configuration and `eula.txt`.

To test just one version, keep only that version in the list.

## Choose a server JAR

Set `jarUrl` inside your launch task. The examples use the `JarUrl` import from the [Kotlin build](../README.md#run-paper).

| Source | Kotlin value | What to supply |
| --- | --- | --- |
| Paper | `JarUrl.Paper("1.21.11")` | Minecraft version. |
| Folia | `JarUrl.Folia("1.21.11")` | Minecraft version with a Folia build. |
| Velocity | `JarUrl.Velocity("3.4.0-SNAPSHOT")` | Proxy version, including the `-SNAPSHOT` suffix when applicable. |
| Fabric | `JarUrl.Fabric("1.21.11")` | Minecraft version and an optional loader version. The task selects a stable loader if you omit it. |
| Local JAR | `JarUrl.LocalFile(file("servers/spigot.jar"))` | A `File` or `Path` to copy into the server directory. |

For Paper, Folia and Velocity, the task looks up the highest build number for that version on each launch. It uses the `server:default` download unless you pass another `type`. To pin a build, use a local JAR or `JarUrl { url }` where `url` is a string containing a direct HTTPS download link.

`JarUrl.Waterfall` is deprecated because Waterfall is no longer maintained.

Mohist retired the API used by `JarUrl.Mohist(version, forgeVersion)` in plugin 4.0.2. Use `LocalFile` with a Mohist JAR for your chosen Forge version.

## Configure the server

To run a local Spigot JAR and keep its world across `clean` builds, put the original JAR in `servers/spigot.jar` and add this task to the [Kotlin build](../README.md#run-paper).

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

| Task property | Default | Purpose |
| --- | --- | --- |
| `jarUrl` | Required | Selects the server JAR. |
| `jarName` | `server.jar` | Names the copy in the server directory. |
| `serverDirectory` | `build/MinecraftServer` | Sets the working directory for the server and its data. Use an absolute path. |
| `jvmArgument` | Empty list | Passes JVM options before `-jar`. |
| `serverArgument` | Empty list | Passes arguments after the JAR path. |
| `nogui` | `true` | Appends `nogui`. Set to `false` for software that does not accept this argument. |
| `agreeEula` | `false` | Leaves `eula.txt` alone by default. Setting it to `true` writes `eula=true`. Only enable this if you agree to the [Minecraft EULA](https://www.minecraft.net/en-us/eula). |

If Gradle reports `Option 'jarUrl' cannot be cast`, set these properties in the build script and put the launch task last on the command line. Use `./gradlew tasks --group minecraft` to list the tasks. On Gradle 9.8, `help --task` also triggers this error for launch tasks.

### Refresh a cached JAR

The task reuses `server.jar` when the resolved URL matches the one in `server.jar.txt`. Replacing a local file at the same path leaves the cached copy unchanged. If you switch local paths, the copy can fail because the destination already exists.

Stop the server and move the cached JAR out of the server directory. On the next launch the task copies or downloads it again. Keep the original JAR outside the server directory so the source and destination are separate.
