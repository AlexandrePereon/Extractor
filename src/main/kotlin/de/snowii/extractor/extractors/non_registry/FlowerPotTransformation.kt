package de.snowii.extractor.extractors.non_registry

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import de.snowii.extractor.Extractor
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.block.FlowerPotBlock

class FlowerPotTransformation : Extractor.Extractor {
    override fun fileName(): String {
        return "flower_pot_transformations.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        // Every potted block's content, read from the registered pots themselves: Forge keeps
        // them in the empty pot's own map and leaves FlowerPotBlock.POTTED_BY_CONTENT empty. In
        // block registry order (POTTED_BY_CONTENT is a HashMap: the keys' order never mattered).
        val flowerPotsJson = JsonObject()
        for (pottedBlock in BuiltInRegistries.BLOCK) {
            if (pottedBlock !is FlowerPotBlock) continue
            val block = pottedBlock.potted
            if (BuiltInRegistries.BLOCK.getId(block) == 0) continue
            flowerPotsJson.add(
                BuiltInRegistries.ITEM.getId(block.asItem()).toString(),
                JsonPrimitive(BuiltInRegistries.BLOCK.getId(pottedBlock)))
        }

        return flowerPotsJson
    }
}