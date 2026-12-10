package legendaru.item.network

import legendaru.item.Legendaruitem
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

data class ShadowStealthSyncPayload(val entityId: Int, val durationTicks: Int) : CustomPacketPayload {

    companion object {
        val TYPE = CustomPacketPayload.Type<ShadowStealthSyncPayload>(
            Legendaruitem.id("shadow_stealth_sync")
        )

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ShadowStealthSyncPayload> =
            StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ShadowStealthSyncPayload::entityId,
                ByteBufCodecs.VAR_INT, ShadowStealthSyncPayload::durationTicks,
                ::ShadowStealthSyncPayload
            )
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE
}
