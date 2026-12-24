package de.snowii.extractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import de.snowii.extractor.Extractor
import net.minecraft.resources.RegistryDataLoader
import net.minecraft.server.MinecraftServer

// The datapack (dynamic) registries the server loads, in RegistryDataLoader's order: the
// synchronized ones, sent to the client as RegistryData in configuration, and the world /
// dimension ones, kept on the server. Mods append theirs to these lists (Create's
// `create:potato_projectile/type`), so a dump with mods loaded lists them. A datapack's files
// for a registry sit in `data/<entry namespace>/<registry path>/`: the registry's namespace is
// not in the folder, so the server cannot tell a registry from a folder name; it reads this.
class DynamicRegistries : Extractor.Extractor {
    override fun fileName(): String {
        return "dynamic_registries.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        fun keys(list: List<RegistryDataLoader.RegistryData<*>>): JsonArray {
            val out = JsonArray()
            for (data in list) {
                out.add(data.key().identifier().toString())
            }
            return out
        }
        val out = JsonObject()
        out.add("synchronized", keys(RegistryDataLoader.SYNCHRONIZED_REGISTRIES))
        out.add("world", keys(RegistryDataLoader.WORLD_REGISTRIES))
        out.add("dimension", keys(RegistryDataLoader.DIMENSION_REGISTRIES))
        return out
    }
}
