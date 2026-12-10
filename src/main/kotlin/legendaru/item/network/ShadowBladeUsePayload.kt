package legendaru.item.network

import legendaru.item.Legendaruitem
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

class ShadowBladeUsePayload : CustomPacketPayload {

    companion object {
        val INSTANCE = ShadowBladeUsePayload()
        val TYPE = CustomPacketPayload.Type<ShadowBladeUsePayload>(
            Legendaruitem.id("shadow_blade_use")
        )

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ShadowBladeUsePayload> =
            StreamCodec.unit(INSTANCE)
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE
}
