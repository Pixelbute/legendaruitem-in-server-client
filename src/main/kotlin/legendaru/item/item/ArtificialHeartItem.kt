package legendaru.item.item

import legendaru.item.network.HeartAnimationPayload
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import java.util.function.Consumer

class ArtificialHeartItem(properties: Properties) : Item(properties) {

    companion object {
        const val ARTIFICIAL_HEALTH_CAP = 20.0
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)

        if (!level.isClientSide && player is ServerPlayer) {
            val healthAttr = player.getAttribute(Attributes.MAX_HEALTH)
            if (healthAttr != null) {
                val currentOffset = healthAttr.getModifier(HeartItem.LIFESTEAL_MODIFIER_ID)?.amount ?: 0.0
                val baseLifestealHealth = 20.0 + currentOffset

                if (baseLifestealHealth >= ARTIFICIAL_HEALTH_CAP) {
                    player.displayClientMessage(
                        Component.literal("§cИскусственное сердце не может восполнить больше 10 сердец (20 HP)!"),
                        true
                    )
                    return InteractionResult.FAIL
                }

                // 1. Прибавляем 2 HP к модификатору Lifesteal
                HeartItem.updatePlayerHealthModifier(player, 2.0)
                player.heal(2.0f)

                // 2. Отправляем пакет клиенту для анимации сердца
                ServerPlayNetworking.send(player, HeartAnimationPayload(stack.copy()))

                // 3. Звук тотема
                level.playSound(
                    null, player.x, player.y, player.z,
                    SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.2f
                )

                // 4. Забираем предмет (если не креатив)
                if (!player.abilities.instabuild) {
                    stack.shrink(1)
                }

                player.displayClientMessage(Component.literal("§aВы использовали искусственное сердце! (+1 сердце)"), true)
            }
        }

        return InteractionResult.SUCCESS
    }

    @Deprecated("Deprecated in Java")
    override fun appendHoverText(
        stack: net.minecraft.world.item.ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        tooltipAdder.accept(Component.literal("§7Восполняет потерянное здоровье (+1 сердце)"))
        tooltipAdder.accept(Component.literal("§8Максимум: 10 сердец (20 HP)"))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
