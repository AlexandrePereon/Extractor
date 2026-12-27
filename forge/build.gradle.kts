// The MinecraftForge variant of the Extractor: the same extractors (the root project's
// src/main/kotlin and src/main/java, mixins included) run on a Forge server, for mods that
// have only a Forge build. Only the loader-facing files are its own: `Extractor.kt` (the
// entry point and the fake player) and `extractors/SyncedRegistries.kt` (the registries
// Forge's handshake syncs) replace the Fabric ones; the access widener is converted into an
// access transformer, as the NeoForge variant does (neoforge/build.gradle.kts).
//
//   ./gradlew :forge:runServer --no-daemon [-PextractorRunDir=<dir>]
//
// (scripts/extract-forge.sh). The run is named `server`: ForgeGradle takes a run's main class
// and arguments from Forge's userdev run of the same name. So the Fabric run is called by its
// path, `./gradlew :runServer` (scripts/extract.sh): a bare `runServer` would run both.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm")
    id("net.minecraftforge.gradle") version "7.0.42"
}

val forgeVersion = providers.gradleProperty("forge_version").getOrElse("66.1.13")
val minecraftVersion = project.property("minecraft_version") as String

version = project.property("mod_version") as String
group = project.property("maven_group") as String
base {
    archivesName.set("${project.property("archives_base_name")}-forge")
}

val targetJavaVersion = 25
java {
    toolchain.languageVersion = JavaLanguageVersion.of(targetJavaVersion)
}

val shared = rootProject.file("src/main")
// The root project's files that talk to Fabric: replaced by this project's own.
val fabricOnly = setOf(
    "de/snowii/extractor/Extractor.kt",
    "de/snowii/extractor/extractors/SyncedRegistries.kt",
    "fabric.mod.json",
    "extractor.accesswidener",
)
fun fromShared(element: FileTreeElement) =
    element.file.toPath().startsWith(shared.toPath()) && element.relativePath.pathString in fabricOnly

// Fabric's access widener as Forge's access transformer, so the two never drift. Written at
// configuration time: ForgeGradle reads the transformer when it resolves the Minecraft
// dependency, before any task runs.
val accessWidener = shared.resolve("resources/extractor.accesswidener")
val accessTransformerFile = layout.buildDirectory.file("generated/accesstransformer/META-INF/accesstransformer.cfg").get().asFile
run {
    val lines = mutableListOf("# Generated from src/main/resources/extractor.accesswidener: do not edit.")
    for (raw in accessWidener.readLines()) {
        val line = raw.substringBefore('#').trim()
        if (line.isEmpty() || line.startsWith("accessWidener")) continue
        val parts = line.split(Regex("\\s+"))
        val modifier = when (parts[0]) {
            "accessible" -> "public"
            "extendable", "mutable" -> "public-f"
            else -> throw GradleException("unknown access widener entry: $raw")
        }
        val owner = parts[2].replace('/', '.')
        lines += when (parts[1]) {
            "class" -> "$modifier $owner"
            "method" -> "$modifier $owner ${parts[3]}${parts[4]}"
            "field" -> "$modifier $owner ${parts[3]}"
            else -> throw GradleException("unknown access widener entry: $raw")
        }
    }
    val text = lines.joinToString("\n", postfix = "\n")
    if (!accessTransformerFile.isFile || accessTransformerFile.readText() != text) {
        accessTransformerFile.parentFile.mkdirs()
        accessTransformerFile.writeText(text)
    }
}

sourceSets.main {
    kotlin.srcDir(shared.resolve("kotlin"))
    kotlin.exclude { fromShared(it) }
    java.srcDir(shared.resolve("java"))
    resources.srcDir(shared.resolve("resources"))
    resources.srcDir(accessTransformerFile.parentFile.parentFile)
    resources.exclude { fromShared(it) }
    // ForgeGradle merges Java's classes and the resources into one directory
    // (`net.minecraftforge.gradle.merge-source-sets`, gradle.properties): Kotlin's classes go
    // there too, or they would be a second module ("main") exporting the mod's packages.
    kotlin.destinationDirectory.set(java.destinationDirectory)
}

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    mavenCentral()
}

// Kotlin's standard library and kotlin-reflect, put on the run's classpath beside Forge's
// libraries (the entry point itself is a javafml mod: Kotlin for Forge has no Forge 66 build).
val kotlinRuntime: Configuration = configurations.create("kotlinRuntime")

dependencies {
    implementation(minecraft.dependency("net.minecraftforge:forge:$minecraftVersion-$forgeVersion"))
    kotlinRuntime(kotlin("stdlib"))
    kotlinRuntime(kotlin("reflect"))
    implementation(kotlin("reflect"))
}

minecraft {
    accessTransformer.from(accessTransformerFile)

    runs {
        // `-PextractorRunDir=<dir>` runs the server (and writes the dump) in that directory,
        // with its `mods/`, as the Fabric run does.
        register("server") {
            workingDir.set(file(providers.gradleProperty("extractorRunDir").getOrElse("run")))
            // The mixins come with the mod's manifest (`MixinConfigs`, src/main/resources/META-INF/
            // MANIFEST.MF), as in a Forge mod jar: `--mixin.config` reads the configuration before
            // the mod's directory is on any class loader.
            args("--nogui")
            extraLibraries(kotlinRuntime)
            // One mod from the source set's outputs (Kotlin's and Java's classes, resources).
            mods {
                register("extractor") {
                    source(sourceSets.main.get())
                }
            }
        }
    }
}

tasks.processResources {
    val props = mapOf(
        "version" to project.version.toString(),
        "forge_version" to forgeVersion,
        "minecraft_version" to minecraftVersion,
    )
    inputs.properties(props)
    filteringCharset = "UTF-8"
    filesMatching("META-INF/mods.toml") {
        expand(props)
    }
}

// Java's compilation reads Kotlin's classes, now in the directory the resources go to.
tasks.named("compileJava") {
    mustRunAfter(tasks.processResources)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(targetJavaVersion)
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.fromTarget(targetJavaVersion.toString()))
}
