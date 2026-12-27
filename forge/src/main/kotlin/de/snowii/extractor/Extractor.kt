package de.snowii.extractor

import com.google.gson.JsonElement
import com.mojang.authlib.GameProfile
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ClientInformation
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraftforge.event.server.ServerStartedEvent
import net.minecraftforge.fml.common.Mod
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.UUID


// MinecraftForge's entry point (a plain javafml mod; Kotlin's runtime is put on the run's
// classpath by forge/build.gradle.kts). The extractor list and the dump loop are the Fabric
// run's: see the shared Extractors.kt. As on NeoForge, the extractors are built once the
// server has started: a Forge mod is constructed before the registries are filled.
@Mod("extractor")
class Extractor {
    private val modID: String = "pumpkin_extractor"
    private val logger: Logger = LoggerFactory.getLogger(modID)

    init {
        logger.info("Starting Pumpkin Extractor (Forge)")

        val outputDirectory = Extractors.outputDirectory(logger)
        if (outputDirectory != null) {
            ServerStartedEvent.BUS.addListener { event: ServerStartedEvent ->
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
        // Forge 66 has no fake player: a plain ServerPlayer with the profile Fabric API's
        // FakePlayer.get and NeoForge's FakePlayerFactory.getMinecraft use (Entities' player
        // poses read only its dimensions).
        fun fakePlayer(level: ServerLevel): ServerPlayer = ServerPlayer(
            level.server,
            level,
            GameProfile(UUID.fromString("41C82C87-7AfB-4024-BA57-13D2C99CAE77"), "[Minecraft]"),
            ClientInformation.createDefault(),
        )
    }
}
