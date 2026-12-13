package legendaru.item.item

import legendaru.item.config.ModConfig
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.particles.PowerParticleOption
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import java.util.function.Consumer
import kotlin.math.ceil

class DragonKatanaItem(properties: Properties) : Item(properties) {

    companion object {
        private const val TAG_CHARGES = "TeleportCharges"
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)

        if (!level.isClientSide && level is ServerLevel) {
            val cfg = ModConfig.data
            val maxCharges = cfg.dragonKatanaMaxCharges.coerceIn(1, 10)
            val distance = cfg.dragonKatanaTeleportDistance.coerceIn(1.0, 50.0)
            val cooldownTicks = cfg.dragonKatanaCooldownSeconds.coerceAtLeast(1) * 20

            val customData = stack.get(DataComponents.CUSTOM_DATA)
            val currentCharges = (customData?.copyTag()?.getIntOr(TAG_CHARGES, maxCharges) ?: maxCharges)
                .coerceIn(1, maxCharges)

            val lookDir = player.lookAngle.normalize()
            val startPos = player.position()
            var targetPos = startPos

            val steps = ceil(distance * 2.0).toInt().coerceAtLeast(1)
            val stepSize = distance / steps

            for (i in 1..steps) {
                val candidate = startPos.add(lookDir.scale(stepSize * i))
                if (isSafeLocation(level, candidate)) {
                    targetPos = candidate
                } else {
                    break
                }
            }

            val dragonParticle = PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0f)

            level.sendParticles(dragonParticle, player.x, player.y + 1.0, player.z, 25, 0.35, 0.5, 0.35, 0.04)
            level.playSound(null, player.x, player.y, player.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.15f)

            player.teleportTo(targetPos.x, targetPos.y, targetPos.z)
            player.resetFallDistance()

            level.sendParticles(dragonParticle, targetPos.x, targetPos.y + 1.0, targetPos.z, 30, 0.35, 0.5, 0.35, 0.05)
            level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.3f)

            val remaining = currentCharges - 1
            if (remaining <= 0) {
                CustomData.update(DataComponents.CUSTOM_DATA, stack) { tag: CompoundTag ->
                    tag.putInt(TAG_CHARGES, maxCharges)
                }
                player.cooldowns.addCooldown(stack, cooldownTicks)
                player.displayClientMessage(Component.literal("§dЗаряды телепорта исчерпаны! Перезарядка ${cfg.dragonKatanaCooldownSeconds} сек."), true)
            } else {
                CustomData.update(DataComponents.CUSTOM_DATA, stack) { tag: CompoundTag ->
                    tag.putInt(TAG_CHARGES, remaining)
                }
                player.cooldowns.addCooldown(stack, 5)
                player.displayClientMessage(Component.literal("§dОсталось телепортов: §f$remaining / $maxCharges"), true)
            }

            if (cfg.dragonKatanaDurabilityCost != 0 && !player.abilities.instabuild) {
                val slot = if (hand == InteractionHand.MAIN_HAND) EquipmentSlot.MAINHAND else EquipmentSlot.OFFHAND
                stack.hurtAndBreak(cfg.dragonKatanaDurabilityCost, player, slot)
            }
        }

        return InteractionResult.SUCCESS
    }

    private fun isSafeLocation(level: ServerLevel, pos: Vec3): Boolean {
        val feetPos = BlockPos.containing(pos.x, pos.y, pos.z)
        val headPos = BlockPos.containing(pos.x, pos.y + 1.0, pos.z)

        val feetBlocked = !level.getBlockState(feetPos).getCollisionShape(level, feetPos).isEmpty
        val headBlocked = !level.getBlockState(headPos).getCollisionShape(level, headPos).isEmpty

        return !feetBlocked && !headBlocked
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        val cfg = ModConfig.data
        val maxCharges = cfg.dragonKatanaMaxCharges.coerceIn(1, 10)
        val currentCharges = (stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getIntOr(TAG_CHARGES, maxCharges) ?: maxCharges)
            .coerceIn(0, maxCharges)

        tooltipAdder.accept(Component.literal("§5Клинок Края"))
        tooltipAdder.accept(Component.literal("§7ПКМ: §dНаправленный телепорт на ${cfg.dragonKatanaTeleportDistance.toInt()} блоков"))
        tooltipAdder.accept(Component.literal("§7Заряды: §f$currentCharges / $maxCharges"))
        tooltipAdder.accept(Component.literal("§8Перезарядка: ${cfg.dragonKatanaCooldownSeconds} сек."))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
