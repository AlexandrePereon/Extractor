package de.snowii.extractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import de.snowii.extractor.Extractor
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.MinecraftServer

// Every built-in registry with its entries in raw-id order, mods' entries included, in
// BuiltInRegistries.REGISTRY's registration order. A loader that syncs registries Fabric
// does not (NeoForge's frozen registry sync sends 29 vanilla registries, every entry, among
// them command argument types, potions, recipe serializers, game events) reads their ids
// here: vanilla's registries, so a Fabric run with the same mods dumps them.
class RegistryTables : Extractor.Extractor {
    override fun fileName(): String {
        return "registries.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        val out = JsonObject()
        @Suppress("UNCHECKED_CAST")
        val registries = BuiltInRegistries.REGISTRY as Registry<Registry<*>>
        for (registry in registries) {
            val name = registries.getKey(registry) ?: continue
            val entries = JsonArray()
            for (id in 0 until registry.size()) {
                @Suppress("UNCHECKED_CAST")
                val value = (registry as Registry<Any>).byId(id) ?: continue
                entries.add(registry.getKey(value).toString())
            }
            out.add(name.toString(), entries)
        }
        return out
    }
}
