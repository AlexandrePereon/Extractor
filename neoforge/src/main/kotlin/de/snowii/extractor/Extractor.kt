package de.snowii.extractor

import com.google.gson.JsonElement
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.common.util.FakePlayerFactory
import net.neoforged.neoforge.event.server.ServerStartedEvent
import org.slf4j.Logger
import org.slf4j.LoggerFactory


// NeoForge's entry point (a plain javafml mod; Kotlin's runtime comes from Kotlin for
// Forge). The extractor list and the dump loop are the Fabric run's: see the shared
// Extractors.kt. The extractors are built once the server has started: a NeoForge mod
// is constructed before the registries are filled, a Fabric `onInitialize` after.
@Mod("extractor")
class Extractor {
    private val modID: String = "pumpkin_extractor"
    private val logger: Logger = LoggerFactory.getLogger(modID)

    init {
        logger.info("Starting Pumpkin Extractor (NeoForge)")

        val outputDirectory = Extractors.outputDirectory(logger)
        if (outputDirectory != null) {
            NeoForge.EVENT_BUS.addListener { event: ServerStartedEvent ->
                Extractors.run(event.server, Extractors.all(), outputDirectory, logger)
            }
        }
    }

    interface Extractor {
        fun fileName(): String

        @Throws(Exception::class)
        fun extract(server: MinecraftServer): JsonElement

        // Mark extractors that are test/dump outputs so they can be exported into a separate folder
        fun isTest(): Boolean = false
    }

    companion object {
        // The loader's fake player (Entities' player poses): NeoForge's "[Minecraft]",
        // the profile Fabric API's FakePlayer.get uses too.
        fun fakePlayer(level: ServerLevel): ServerPlayer = FakePlayerFactory.getMinecraft(level)
    }
}
