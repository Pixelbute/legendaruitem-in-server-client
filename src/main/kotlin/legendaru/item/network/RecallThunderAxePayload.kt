package legendaru.item.network

import legendaru.item.Legendaruitem
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

class RecallThunderAxePayload : CustomPacketPayload {

    companion object {
        val INSTANCE = RecallThunderAxePayload()
        val TYPE = CustomPacketPayload.Type<RecallThunderAxePayload>(
            Legendaruitem.id("recall_thunder_axe")
        )

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, RecallThunderAxePayload> =
            StreamCodec.unit(INSTANCE)
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE
}
