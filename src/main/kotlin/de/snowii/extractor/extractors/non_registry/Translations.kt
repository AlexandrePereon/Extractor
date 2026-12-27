package de.snowii.extractor.extractors.non_registry

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import de.snowii.extractor.Extractor
import net.minecraft.locale.Language
import net.minecraft.server.MinecraftServer
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

class Translations : Extractor.Extractor {
    private val gson: Gson = GsonBuilder().disableHtmlEscaping().create()

    override fun fileName(): String {
        return "en_us.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        // Looked up from Minecraft's own class, as Language does: under Forge's and NeoForge's
        // module layers, the extractor's class sees only its own module's resources.
        val inputStream = Language::class.java.getResourceAsStream("/assets/minecraft/lang/en_us.json")
            ?: throw IllegalArgumentException("Could not find lang en_us.json")

        return inputStream.use { stream ->
            gson.fromJson(
                InputStreamReader(stream, StandardCharsets.UTF_8),
                JsonObject::class.java
            ) as JsonObject
        }
    }
}