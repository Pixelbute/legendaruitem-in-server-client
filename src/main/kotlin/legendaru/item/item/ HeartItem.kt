package legendaru.item.item

import legendaru.item.Legendaruitem
import legendaru.item.network.HeartAnimationPayload
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level

class HeartItem(properties: Properties) : Item(properties) {

    companion object {
        val LIFESTEAL_MODIFIER_ID = Legendaruitem.id("lifesteal_health")
        const val MAX_HEALTH_CAP = 40.0

        fun updatePlayerHealthModifier(player: Player, delta: Double) {
            val attr = player.getAttribute(Attributes.MAX_HEALTH) ?: return

            var currentOffset = 0.0
            val existing = attr.getModifier(LIFESTEAL_MODIFIER_ID)
            if (existing != null) {
                currentOffset = existing.amount
                attr.removeModifier(LIFESTEAL_MODIFIER_ID)
            }

            var newOffset = currentOffset + delta
            if (20.0 + newOffset < 2.0) {
                newOffset = -18.0
            }

            if (newOffset != 0.0) {
                attr.addPermanentModifier(
                    AttributeModifier(
                        LIFESTEAL_MODIFIER_ID,
                        newOffset,
                        AttributeModifier.Operation.ADD_VALUE
                    )
                )
            }
        }
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)

        if (!level.isClientSide && player is ServerPlayer) {
            val healthAttr = player.getAttribute(Attributes.MAX_HEALTH)
            if (healthAttr != null) {
                if (healthAttr.value >= MAX_HEALTH_CAP) {
                    player.displayClientMessage(Component.literal("§cВы достигли максимума здоровья!"), true)
                    return InteractionResult.FAIL
                }

                // 1. Прибавляем 2 HP
                updatePlayerHealthModifier(player, 2.0)
                player.heal(2.0f)

                // 2. Отправляем пакет клиенту для запуска анимации сердца и частиц
                ServerPlayNetworking.send(player, HeartAnimationPayload(stack.copy()))

                // 3. Звук тотема
                level.playSound(
                    null, player.x, player.y, player.z,
                    SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f
                )

                // 4. Забираем предмет (если не креатив)
                if (!player.abilities.instabuild) {
                    stack.shrink(1)
                }

                player.displayClientMessage(Component.literal("§aВы поглотили сердце! (+1 сердце)"), true)
            }
        }

        return InteractionResult.SUCCESS
    }
}
