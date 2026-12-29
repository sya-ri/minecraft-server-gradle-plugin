import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask
import dev.s7a.gradle.minecraft.server.tasks.LaunchMinecraftServerTask.JarUrl
import org.gradle.api.attributes.java.TargetJvmVersion

plugins {
    java
    id("dev.s7a.gradle.minecraft.server")
}

repositories {
    maven(url = "https://repo.papermc.io/repository/maven-public/")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

// Paper supplies the API at runtime. Keep the example compatible with the older servers below.
configurations.compileClasspath {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.278-stable")
}

tasks.register<LaunchMinecraftServerTask>("launchMinecraftServer") {
    jarUrl.set(JarUrl.Paper("26.3"))
    // agreeEula.set(true)
    agreeEula.set(false)
}

tasks.register<LaunchMinecraftServerTask>("testPlugin") {
    dependsOn("build")

    doFirst {
        copy {
            from(layout.buildDirectory.asFile.get().resolve("libs/${project.name}.jar"))
            into(layout.buildDirectory.asFile.get().resolve("MinecraftServer/plugins"))
        }
    }

    jarUrl.set(JarUrl.Paper("26.3"))
    agreeEula.set(true)
}

tasks.register<LaunchMinecraftServerTask>("testPluginMohist") {
    dependsOn("build")

    doFirst {
        copy {
            from(layout.buildDirectory.asFile.get().resolve("libs/${project.name}.jar"))
            into(layout.buildDirectory.asFile.get().resolve("MinecraftServerMohist/plugins"))
        }
    }

    serverDirectory.set(layout.buildDirectory.asFile.get().resolve("MinecraftServerMohist").absolutePath)
    jarUrl.set(JarUrl.Mohist("1.20.1"))
    agreeEula.set(true)
}

tasks.register<LaunchMinecraftServerTask>("testPluginLocal") {
    dependsOn("build")

    doFirst {
        copy {
            from(layout.buildDirectory.asFile.get().resolve("libs/${project.name}.jar"))
            into(layout.buildDirectory.asFile.get().resolve("MinecraftServerLocal/plugins"))
        }
    }

    serverDirectory.set(layout.buildDirectory.asFile.get().resolve("MinecraftServerLocal").absolutePath)
    jarUrl.set(JarUrl.LocalFile(layout.buildDirectory.asFile.get().resolve("MinecraftServer/server.jar"))) // Same as testPlugin
    agreeEula.set(true)
}

listOf(
    "8" to "1.8.8",
    "9" to "1.9.4",
    "10" to "1.10.2",
    "11" to "1.11.2",
    "12" to "1.12.2",
    "13" to "1.13.2",
    "14" to "1.14.4",
    "15" to "1.15.2",
    "16" to "1.16.5",
    "17" to "1.17.1",
    "18" to "1.18.2",
    "19" to "1.19.4",
    "20" to "1.20.4",
    "21" to "1.21.11",
    "26_1_2" to "26.1.2",
    "26_2" to "26.2",
    "26_3" to "26.3",
).forEach { (name, version) ->
    tasks.register<LaunchMinecraftServerTask>("testPlugin$name") {
        dependsOn("build")

        doFirst {
            copy {
                from(layout.buildDirectory.asFile.get().resolve("libs/example.jar"))
                into(layout.buildDirectory.asFile.get().resolve("MinecraftServer$name/plugins"))
            }
        }

        serverDirectory.set(layout.buildDirectory.asFile.get().resolve("MinecraftServer$name").absolutePath)
        jarUrl.set(JarUrl.Paper(version))
        agreeEula.set(true)
    }
}
