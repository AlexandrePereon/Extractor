package de.snowii.extractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import de.snowii.extractor.Extractor
import net.minecraft.server.MinecraftServer
import net.minecraftforge.registries.ForgeRegistry
import net.minecraftforge.registries.RegistryManager
import org.slf4j.LoggerFactory

// MinecraftForge's counterpart of the Fabric run's synced_registries.json: every registry
// Forge's handshake sends a client a snapshot of (`RegistryManager.getRegistryNamesForSyncToClient`,
// the `RegistryList` / `RegistryData` messages: 19 with Forge 66.1.13, its own three included),
// modded or not, each with its entries in the ids the snapshot carries (`ForgeRegistry.getID`).
// Forge has no optional registries: "optional" is always false. (Forge sends the snapshots in a
// HashMap's order; the order here is the registry manager's.)
class SyncedRegistries : Extractor.Extractor {
    override fun fileName(): String {
        return "synced_registries.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        val logger = LoggerFactory.getLogger("pumpkin_extractor")
        val out = JsonObject()
        for (name in RegistryManager.getRegistryNamesForSyncToClient()) {
            val registry: ForgeRegistry<Any> = RegistryManager.ACTIVE.getRegistry(name) ?: continue
            val byId = registry.keys.map { registry.getID(it) to it }.sortedBy { it.first }
            byId.forEachIndexed { index, (id, key) ->
                if (id != index) logger.warn("Forge registry {}: {} has id {}, not {}", name, key, id, index)
            }
            val entries = JsonArray()
            for ((_, key) in byId) entries.add(key.toString())
            val entry = JsonObject()
            entry.addProperty("optional", false)
            entry.add("entries", entries)
            out.add(name.toString(), entry)
        }
        return out
    }
}
