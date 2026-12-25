package de.snowii.extractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import de.snowii.extractor.Extractor
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
import net.neoforged.neoforge.registries.RegistryManager

// NeoForge's counterpart of the Fabric run's synced_registries.json: every built-in
// registry NeoForge syncs to a client (`Registry.doesSync()`, the registries of its
// frozen registry sync), modded or not, in BuiltInRegistries.REGISTRY's order, each
// with its entries in raw-id order. NeoForge has no optional registries: "optional" is
// always false. (NeoForge sends the frozen sync itself in a HashMap's order; the order
// here is the registry's, as the Fabric file's.)
class SyncedRegistries : Extractor.Extractor {
    override fun fileName(): String {
        return "synced_registries.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        val out = JsonObject()
        for (name: Identifier in RegistryManager.getRegistryNamesForSyncToClient()) {
            val registry: Registry<*> = BuiltInRegistries.REGISTRY.getValue(name) ?: continue
            val entries = JsonArray()
            for (id in 0 until registry.size()) {
                @Suppress("UNCHECKED_CAST")
                val value = (registry as Registry<Any>).byId(id) ?: continue
                entries.add(registry.getKey(value).toString())
            }
            val entry = JsonObject()
            entry.addProperty("optional", false)
            entry.add("entries", entries)
            out.add(name.toString(), entry)
        }
        return out
    }
}
