package legendaru.item.world

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import legendaru.item.config.ModConfig
import net.minecraft.network.chat.Component
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType

class MaceLimitSavedData(var createdMaces: Int = 0) : SavedData() {

    companion object {
        private val CODEC: Codec<MaceLimitSavedData> = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.INT.fieldOf("createdMaces").forGetter { it.createdMaces }
            ).apply(instance, ::MaceLimitSavedData)
        }

        private val TYPE = SavedDataType(
            "legendaruitem_mace_limit",
            { MaceLimitSavedData(0) },
            CODEC,
            null
        )

        fun get(server: MinecraftServer): MaceLimitSavedData {
            return server.overworld().dataStorage.computeIfAbsent(TYPE)
        }

        fun canCreateMore(server: MinecraftServer): Boolean {
            val max = ModConfig.data.maxMacesInWorld.coerceAtLeast(0)
            return get(server).createdMaces in 0 until max
        }

        fun tryRegisterNewMace(server: MinecraftServer): Boolean {
            val data = get(server)
            val max = ModConfig.data.maxMacesInWorld.coerceAtLeast(0)
            if (data.createdMaces !in 0 until max) {
                return false
            }
            data.createdMaces += 1
            data.setDirty()
            return true
        }

        fun unregisterMace(server: MinecraftServer) {
            val data = get(server)
            if (data.createdMaces in 1..Int.MAX_VALUE) {
                data.createdMaces -= 1
                data.setDirty()
                val max = ModConfig.data.maxMacesInWorld.coerceAtLeast(0)
                server.playerList.broadcastSystemMessage(
                    Component.literal(
                        "§eОдна из булав была уничтожена! В мире создано булав: §f${data.createdMaces} / $max"
                    ),
                    false
                )
            }
        }
    }
}
