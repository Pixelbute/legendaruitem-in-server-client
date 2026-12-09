package legendaru.item.network

import legendaru.item.Legendaruitem
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.world.item.ItemStack

data class HeartAnimationPayload(val stack: ItemStack) : CustomPacketPayload {

    companion object {
        val TYPE = CustomPacketPayload.Type<HeartAnimationPayload>(
            Legendaruitem.id("heart_animation")
        )

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, HeartAnimationPayload> =
            StreamCodec.composite(
                ItemStack.STREAM_CODEC,
                HeartAnimationPayload::stack,
                ::HeartAnimationPayload
            )
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE
}
