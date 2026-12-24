package legendaru.item.world

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType

class DragonKatanaSavedData(var claimed: Boolean = false) : SavedData() {

    companion object {
        private val CODEC: Codec<DragonKatanaSavedData> = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.BOOL.fieldOf("claimed").forGetter { it.claimed }
            ).apply(instance, ::DragonKatanaSavedData)
        }

        private val TYPE = SavedDataType(
            "legendaruitem_dragon_katana",
            { DragonKatanaSavedData(false) },
            CODEC,
            null
        )

        fun get(server: MinecraftServer): DragonKatanaSavedData {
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

