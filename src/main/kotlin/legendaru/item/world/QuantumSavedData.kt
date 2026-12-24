package legendaru.item.world

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.UUIDUtil
import net.minecraft.server.MinecraftServer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType
import java.util.UUID

class QuantumSavedData(initialChannels: Map<UUID, ItemStack> = emptyMap()) : SavedData() {
    val channels: MutableMap<UUID, ItemStack> = initialChannels.toMutableMap()

    fun createChannel(uuid: UUID, initialStack: ItemStack) {
        channels[uuid] = initialStack.copy()
        setDirty()
    }

    fun getReference(uuid: UUID): ItemStack? = channels[uuid]

    fun updateChannel(uuid: UUID, newStack: ItemStack) {
        if (newStack.isEmpty) {
            channels.remove(uuid)
        } else {
            channels[uuid] = newStack.copy()
        }
        setDirty()
    }

    companion object {
        private val CHANNELS_CODEC: Codec<Map<UUID, ItemStack>> = Codec.unboundedMap(
            UUIDUtil.STRING_CODEC,
            ItemStack.CODEC
        )

        private val CODEC: Codec<QuantumSavedData> = RecordCodecBuilder.create { instance ->
            instance.group(
                CHANNELS_CODEC.optionalFieldOf("Channels", emptyMap()).forGetter { data ->
                    data.channels.filterValues { !it.isEmpty }
                }
            ).apply(instance, ::QuantumSavedData)
        }

        private val TYPE = SavedDataType(
            "legendaruitem_quantum",
            { QuantumSavedData() },
            CODEC,
            null
        )

        fun get(server: MinecraftServer): QuantumSavedData {
            return server.overworld().dataStorage.computeIfAbsent(TYPE)
        }
    }
}
