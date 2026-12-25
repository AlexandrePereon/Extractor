package de.snowii.extractor

import com.google.gson.JsonElement
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.entity.FakePlayer
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import org.slf4j.Logger
import org.slf4j.LoggerFactory


// Fabric's entry point. The extractor list and the dump loop are shared with the
// NeoForge variant (neoforge/): see Extractors.kt.
class Extractor : ModInitializer {
    private val modID: String = "pumpkin_extractor"
    private val logger: Logger = LoggerFactory.getLogger(modID)

    override fun onInitialize() {
        logger.info("Starting Pumpkin Extractor")

        val extractors = Extractors.all()
        val outputDirectory = Extractors.outputDirectory(logger) ?: return

        ServerLifecycleEvents.SERVER_STARTED.register(ServerLifecycleEvents.ServerStarted { server: MinecraftServer ->
            Extractors.run(server, extractors, outputDirectory, logger)
        })
    }

    interface Extractor {
        fun fileName(): String

        @Throws(Exception::class)
        fun extract(server: MinecraftServer): JsonElement

        // Mark extractors that are test/dump outputs so they can be exported into a separate folder
        fun isTest(): Boolean = false
    }

    companion object {
        // The loader's fake player (Entities' player poses).
        fun fakePlayer(level: ServerLevel): ServerPlayer = FakePlayer.get(level)
    }
}
