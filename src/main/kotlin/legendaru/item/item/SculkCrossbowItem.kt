package legendaru.item.item

import legendaru.item.config.ModConfig
import legendaru.item.entity.SonicArrowEntity
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import java.util.function.Consumer

class SculkCrossbowItem(properties: Properties) : CrossbowItem(properties) {

    companion object {
        const val CHARGE_TICKS = 25
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        player.startUsingItem(hand)
        if (!level.isClientSide) {
            level.playSound(
                null, player.x, player.y, player.z,
                SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 1.0f, 0.8f
            )
        }
        return InteractionResult.CONSUME
    }

    override fun releaseUsing(stack: ItemStack, level: Level, entity: LivingEntity, timeLeft: Int): Boolean {
        if (entity !is Player) return false

        val usedTicks = getUseDuration(stack, entity) - timeLeft
        if (usedTicks in 0 until CHARGE_TICKS) {
            return false
        }

        if (!level.isClientSide && level is ServerLevel) {
            val cfg = ModConfig.data
            val cooldownTicks = cfg.sculkCrossbowCooldownSeconds.coerceAtLeast(1) * 20

            val angles = listOf(-12.0f, 0.0f, 12.0f)
            for (yawOffset in angles) {
                val wave = SonicArrowEntity(level, entity)
                wave.shootFromRotation(entity, entity.xRot, entity.yRot + yawOffset, 0.0f, 3.0f, 0.0f)
                level.addFreshEntity(wave)
            }

            level.playSound(
                null, entity.x, entity.y, entity.z,
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4f, 1.1f
            )

            entity.cooldowns.addCooldown(stack, cooldownTicks)

            if (cfg.sculkCrossbowDurabilityCost != 0 && !entity.abilities.instabuild) {
                val slot = if (entity.usedItemHand == InteractionHand.MAIN_HAND) EquipmentSlot.MAINHAND else EquipmentSlot.OFFHAND
                stack.hurtAndBreak(cfg.sculkCrossbowDurabilityCost, entity, slot)
            }
        }

        return true
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        val cfg = ModConfig.data
        tooltipAdder.accept(Component.literal("§3Легендарное оружие Глубин"))
        tooltipAdder.accept(Component.literal("§7Зажать ПКМ: §bМультишот из 3 звуковых волн Вардена §7(всегда §c${cfg.sculkCrossbowDamage.toInt()} ХП§7)"))
        tooltipAdder.accept(Component.literal("§7Попадание: §bВзрыв и заражение краёв скалком"))
        tooltipAdder.accept(Component.literal("§8Перезарядка: ${cfg.sculkCrossbowCooldownSeconds} сек."))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
