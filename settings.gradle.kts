pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") {
            name = "Fabric"
        }
        gradlePluginPortal()
    }
    plugins {
        kotlin("jvm") version "2.4.10"
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// The NeoForge variant (neoforge/build.gradle.kts): the same extractors on a NeoForge
// server. Its run task is `:neoforge:runNeoServer`; `:runServer` stays Fabric's.
include("neoforge")
// The Forge variant (forge/build.gradle.kts): the same extractors on a MinecraftForge server.
// Its run task is `:forge:runServer`; Fabric's is called by its path, `:runServer`.
include("forge")
