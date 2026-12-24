package legendaru.item.world

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType

class SculkCrossbowSavedData(var claimed: Boolean = false) : SavedData() {

    companion object {
        private val CODEC: Codec<SculkCrossbowSavedData> = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.BOOL.fieldOf("claimed").forGetter { it.claimed }
            ).apply(instance, ::SculkCrossbowSavedData)
        }

        private val TYPE = SavedDataType(
            "legendaruitem_sculk_crossbow",
            { SculkCrossbowSavedData(false) },
            CODEC,
            null
        )

        fun get(server: MinecraftServer): SculkCrossbowSavedData {
            return server.overworld().dataStorage.computeIfAbsent(TYPE)
        }

        fun tryClaim(server: MinecraftServer): Boolean {
            val data = get(server)
            if (data.claimed) return false
            data.claimed = true
            data.setDirty()
            return true
        }
    }
}
