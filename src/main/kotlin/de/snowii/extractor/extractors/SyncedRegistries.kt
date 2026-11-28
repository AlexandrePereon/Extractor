package de.snowii.extractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import de.snowii.extractor.Extractor
import net.fabricmc.fabric.api.event.registry.RegistryAttribute
import net.fabricmc.fabric.api.event.registry.RegistryAttributeHolder
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.MinecraftServer

// Every registry Fabric's registry sync sends with the mods loaded: the ones both
// SYNCED and MODDED, in the order Fabric walks them (BuiltInRegistries.REGISTRY's key
// set), each with its entries in raw-id order. A server dictating ids sends exactly
// these; a mod that adds a mob effect or a recipe book category makes Fabric sync
// registries no other dump lists.
class SyncedRegistries : Extractor.Extractor {
    override fun fileName(): String {
        return "synced_registries.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        val out = JsonObject()
        for (key in BuiltInRegistries.REGISTRY.keySet()) {
            val registry: Registry<*> = BuiltInRegistries.REGISTRY.getValue(key) ?: continue
            val attributes = RegistryAttributeHolder.get(registry)
            if (!attributes.hasAttribute(RegistryAttribute.SYNCED) || !attributes.hasAttribute(RegistryAttribute.MODDED)) {
                continue
            }
            val entries = JsonArray()
            for (id in 0 until registry.size()) {
                @Suppress("UNCHECKED_CAST")
                val value = (registry as Registry<Any>).byId(id) ?: continue
                entries.add(registry.getKey(value).toString())
            }
            val entry = JsonObject()
            entry.addProperty("optional", attributes.hasAttribute(RegistryAttribute.OPTIONAL))
            entry.add("entries", entries)
            out.add(key.toString(), entry)
        }
        return out
    }
}
