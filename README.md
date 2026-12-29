# minecraft-server-gradle-plugin

[![Pre Merge Checks](https://github.com/sya-ri/minecraft-server-gradle-plugin/actions/workflows/pre-merge.yaml/badge.svg)](https://github.com/sya-ri/minecraft-server-gradle-plugin/actions/workflows/pre-merge.yaml)
[![License](https://img.shields.io/github/license/sya-ri/minecraft-server-gradle-plugin.svg)](LICENSE)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/dev.s7a.gradle.minecraft.server?label=Gradle%20Plugin%20Portal)](https://plugins.gradle.org/plugin/dev.s7a.gradle.minecraft.server)

Run a Minecraft server from your Gradle build. [Choose a server JAR](docs/usage.md#choose-a-server-jar) to download or use a local copy. You can also [test your plugin on multiple Paper versions](docs/usage.md#test-a-plugin-on-multiple-paper-versions) with a separate world for each one.

## Run Paper

Run your project's Gradle Wrapper with Java 21, the [recommended Java version for Paper 1.21.11](https://docs.papermc.io/paper/getting-started/#requirements).

Apply the plugin and register a `LaunchMinecraftServerTask` for each server you want to run. Add this to `build.gradle.kts` or use the [Groovy example for `build.gradle`](docs/usage.md#use-groovy).

```kotlin
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask.JarUrl

plugins {
    id("dev.s7a.gradle.minecraft.server") version "4.0.2"
}

tasks.register<LaunchMinecraftServerTask>("launchMinecraftServer") {
    jarUrl.set(JarUrl.Paper("1.21.11"))
}
```

Check that `launchMinecraftServer` appears under **Minecraft tasks**, then run it. The launch task needs access to the Gradle project at execution time, so disable the configuration cache for that command.

```sh
./gradlew tasks --group minecraft
./gradlew --no-configuration-cache launchMinecraftServer
```

On the first run, Paper writes `build/MinecraftServer/eula.txt` and stops. Read the [Minecraft EULA](https://www.minecraft.net/en-us/eula). If you agree, change `eula=false` to `eula=true` in that file and repeat the launch command.

When Paper prints `Done`, you can join at `localhost`. Type `stop` in the console to save the world and shut down.

In a Java project, `./gradlew clean` deletes the default server directory, including worlds. To keep your data, [set `serverDirectory` outside the build directory](docs/usage.md#configure-the-server).
