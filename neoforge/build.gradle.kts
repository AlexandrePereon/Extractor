// The NeoForge variant of the Extractor: the same extractors (the root project's
// src/main/kotlin and src/main/java, mixins included) run on a NeoForge server, for
// mods that have only a NeoForge build. Only the loader-facing files are its own:
// `Extractor.kt` (the entry point and the fake player) and
// `extractors/SyncedRegistries.kt` (the registries NeoForge syncs) replace the Fabric
// ones; the access widener is converted into an access transformer at build time.
//
//   ./gradlew :neoforge:runNeoServer --no-daemon [-PextractorRunDir=<dir>]
//
// (scripts/extract-neoforge.sh). The run is not called `server`: a bare
// `./gradlew runServer` (scripts/extract.sh) would run it beside Fabric's.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm")
    id("net.neoforged.moddev") version "2.0.151"
}

val neoforgeVersion = providers.gradleProperty("neoforge_version").getOrElse("26.3.0.119")
val kffVersion = providers.gradleProperty("kff_version").getOrElse("6.6.0")
val minecraftVersion = project.property("minecraft_version") as String

version = project.property("mod_version") as String
group = project.property("maven_group") as String
base {
    archivesName.set("${project.property("archives_base_name")}-neoforge")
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

// Fabric's access widener as NeoForge's access transformer, so the two never drift.
// (With Minecraft recompiled, a protected method made public would also need every
// vanilla override still declared protected: recompilation is disabled below.)
val accessWidener = shared.resolve("resources/extractor.accesswidener")
val generatedAt = layout.buildDirectory.dir("generated/accesstransformer")
val generateAccessTransformer = tasks.register("generateAccessTransformer") {
    inputs.file(accessWidener)
    outputs.dir(generatedAt)
    doLast {
        val out = generatedAt.get().file("META-INF/accesstransformer.cfg").asFile
        out.parentFile.mkdirs()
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
        out.writeText(lines.joinToString("\n", postfix = "\n"))
    }
}

sourceSets.main {
    kotlin.srcDir(shared.resolve("kotlin"))
    kotlin.exclude { fromShared(it) }
    java.srcDir(shared.resolve("java"))
    resources.srcDir(shared.resolve("resources"))
    resources.srcDir(generateAccessTransformer)
    resources.exclude { fromShared(it) }
}

repositories {
    mavenCentral()
    maven("https://thedarkcolour.github.io/KotlinForForge/") {
        name = "Kotlin for Forge"
        content { includeGroup("thedarkcolour") }
    }
}

dependencies {
    // Kotlin's standard library and kotlin-reflect at run time (the entry point itself
    // is a javafml mod).
    implementation("thedarkcolour:kotlinforforge-neoforge:$kffVersion")
}

neoForge {
    enable {
        version = neoforgeVersion
        // Binary patches on Mojang's jar, as a NeoForge server runs, instead of
        // Minecraft decompiled and recompiled: faster, and the access transformer needs
        // no entries for the vanilla overrides of the methods it widens.
        isDisableRecompilation = true
    }
    accessTransformers.from(generatedAt.map { it.file("META-INF/accesstransformer.cfg") })

    mods {
        register("extractor") {
            sourceSet(sourceSets.main.get())
        }
    }

    // `-PextractorRunDir=<dir>` runs the server (and writes the dump) in that
    // directory, with its `mods/`, as the Fabric run does.
    runs {
        register("neoServer") {
            server()
            gameDirectory.set(file(providers.gradleProperty("extractorRunDir").getOrElse("run")))
            programArgument("--nogui")
        }
    }
}

tasks.named("createMinecraftArtifacts") {
    dependsOn(generateAccessTransformer)
}

tasks.processResources {
    val props = mapOf(
        "version" to project.version.toString(),
        "neoforge_version" to neoforgeVersion,
        "minecraft_version" to minecraftVersion,
        "kff_version" to kffVersion,
    )
    inputs.properties(props)
    filteringCharset = "UTF-8"
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(props)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(targetJavaVersion)
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.fromTarget(targetJavaVersion.toString()))
}
