package legendaru.item.item

import legendaru.item.config.ModConfig
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import java.util.function.Consumer

class DragonKatanaItem(properties: Properties) : Item(properties) {

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)

        if (!level.isClientSide && level is ServerLevel) {
            val cfg = ModConfig.data
            val radius = cfg.dragonKatanaTeleportRadius.coerceIn(2.0, 64.0)
            val cooldownTicks = cfg.dragonKatanaCooldownSeconds.coerceAtLeast(0) * 20

            val oldX = player.x
            val oldY = player.y
            val oldZ = player.z

            var teleported = false
            for (attempt in 0 until 16) {
                val targetX = oldX + (player.random.nextDouble() - 0.5) * 2.0 * radius
                val targetY = Mth.clamp(
                    oldY + (player.random.nextInt((radius * 2).toInt().coerceAtLeast(2)) - radius),
                    level.minY.toDouble(),
                    (level.maxY - 1).toDouble()
                )
                val targetZ = oldZ + (player.random.nextDouble() - 0.5) * 2.0 * radius

                if (player.isPassenger) {
                    player.stopRiding()
                }

                if (player.randomTeleport(targetX, targetY, targetZ, true)) {
                    teleported = true
                    break
                }
            }

            if (teleported) {
                player.fallDistance = 0.0

                level.sendParticles(ParticleTypes.PORTAL, oldX, oldY + 1.0, oldZ, 35, 0.4, 0.6, 0.4, 0.1)
                level.playSound(null, oldX, oldY, oldZ, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f)
                level.playSound(null, player.x, player.y, player.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.1f)

                if (cooldownTicks > 0) {
                    player.cooldowns.addCooldown(stack, cooldownTicks)
                }

                if (cfg.dragonKatanaDurabilityCost > 0) {
                    val slot = if (hand == InteractionHand.MAIN_HAND) EquipmentSlot.MAINHAND else EquipmentSlot.OFFHAND
                    stack.hurtAndBreak(cfg.dragonKatanaDurabilityCost, player, slot)
                }

                return InteractionResult.SUCCESS
            }
        }

        return InteractionResult.PASS
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        val cfg = ModConfig.data
        tooltipAdder.accept(Component.literal("§5Легендарный клинок Дракона"))
        tooltipAdder.accept(Component.literal("§7Усиленный незеритовый клинок (§c1.5× урон§7)"))
        tooltipAdder.accept(Component.literal("§7ПКМ: §dСлучайный телепорт в радиусе ${cfg.dragonKatanaTeleportRadius.toInt()} блоков"))
        tooltipAdder.accept(Component.literal("§8Перезарядка: ${cfg.dragonKatanaCooldownSeconds} сек."))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
