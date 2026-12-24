package legendaru.item.item

import legendaru.item.config.ModConfig
import legendaru.item.entity.SonicArrowEntity
import net.minecraft.core.component.DataComponents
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
import net.minecraft.world.item.Items
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.ChargedProjectiles
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import java.util.function.Consumer

class SculkCrossbowItem(properties: Properties) : CrossbowItem(properties) {

    companion object {
        const val CHARGE_TICKS = 25
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)

        // Если арбалет уже заряжен — стреляем при нажатии ПКМ
        if (isCharged(stack)) {
            fireSonicWaves(level, player, stack, hand)
            return InteractionResult.CONSUME
        }

        // Если не заряжен — начинаем натяжение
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
        // Если натянули до конца (25 тиков) и ещё не зарядили — фиксируем заряд
        if (usedTicks >= CHARGE_TICKS && !isCharged(stack)) {
            if (!level.isClientSide) {
                // Записываем виртуальный снаряд в компонент, чтобы игра считала арбалет заряженным
                stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(ItemStack(Items.ARROW)))
                level.playSound(
                    null, entity.x, entity.y, entity.z,
                    SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 1.0f, 1.0f
                )
            }
            return true
        }
        return false
    }

    override fun onUseTick(level: Level, entity: LivingEntity, stack: ItemStack, remainingUseDuration: Int) {
        if (!level.isClientSide) {
            val usedTicks = getUseDuration(stack, entity) - remainingUseDuration
            // Звук середины натяжения как у ванильного арбалета
            if (usedTicks == CHARGE_TICKS / 2) {
                level.playSound(
                    null, entity.x, entity.y, entity.z,
                    SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.PLAYERS, 1.0f, 0.9f
                )
            }
        }
    }

    override fun getUseDuration(stack: ItemStack, entity: LivingEntity): Int {
        return 72000
    }

    private fun fireSonicWaves(level: Level, player: Player, stack: ItemStack, hand: InteractionHand) {
        // Очищаем заряд после выстрела
        stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)

        if (!level.isClientSide && level is ServerLevel) {
            val cfg = ModConfig.data
            val cooldownTicks = cfg.sculkCrossbowCooldownSeconds.coerceAtLeast(1) * 20

            val angles = listOf(-12.0f, 0.0f, 12.0f)
            for (yawOffset in angles) {
                val wave = SonicArrowEntity(level, player)
                wave.shootFromRotation(player, player.xRot, player.yRot + yawOffset, 0.0f, 3.0f, 0.0f)
                level.addFreshEntity(wave)
            }

            level.playSound(
                null, player.x, player.y, player.z,
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4f, 1.1f
            )

            player.cooldowns.addCooldown(stack, cooldownTicks)

            if (cfg.sculkCrossbowDurabilityCost != 0 && !player.abilities.instabuild) {
                val slot = if (hand == InteractionHand.MAIN_HAND) EquipmentSlot.MAINHAND else EquipmentSlot.OFFHAND
                stack.hurtAndBreak(cfg.sculkCrossbowDurabilityCost, player, slot)
            }
        }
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
        tooltipAdder.accept(Component.literal("§7Зажать ПКМ: §bЗарядить арбалет"))
        tooltipAdder.accept(Component.literal("§7Нажать ПКМ: §bМультишот из 3 звуковых волн Вардена §7(всегда §c${cfg.sculkCrossbowDamage.toInt()} ХП§7)"))
        tooltipAdder.accept(Component.literal("§7Попадание: §bВзрыв и заражение краёв скалком"))
        tooltipAdder.accept(Component.literal("§8Перезарядка: ${cfg.sculkCrossbowCooldownSeconds} сек."))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
