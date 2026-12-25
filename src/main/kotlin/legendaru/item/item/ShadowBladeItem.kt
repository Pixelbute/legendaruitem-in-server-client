package legendaru.item.item

import legendaru.item.config.ModConfig
import legendaru.item.network.ShadowStealthSyncPayload
import net.fabricmc.fabric.api.networking.v1.PlayerLookup
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import java.util.function.Consumer

class ShadowBladeItem(properties: Properties) : Item(properties) {

    companion object {
        fun activate(player: ServerPlayer, stack: ItemStack, hand: InteractionHand): Boolean {
            if (player.cooldowns.isOnCooldown(stack)) return false

            val level = player.level() as? ServerLevel ?: return false
            val cfg = ModConfig.data

            val fullInvisTicks = cfg.shadowBladeFullInvisibilitySeconds.coerceAtLeast(0) * 20
            val effectInvisTicks = cfg.shadowBladeInvisibilitySeconds.coerceAtLeast(0) * 20
            val speedTicks = cfg.shadowBladeSpeedSeconds.coerceAtLeast(1) * 20
            val speedAmp = (cfg.shadowBladeSpeedLevel - 1).coerceIn(0, 255)
            val cooldownTicks = cfg.shadowBladeCooldownSeconds.coerceAtLeast(0) * 20

            if (effectInvisTicks > 0) {
                player.addEffect(MobEffectInstance(MobEffects.INVISIBILITY, effectInvisTicks, 0, false, false, true))
            }
            player.addEffect(MobEffectInstance(MobEffects.SPEED, speedTicks, speedAmp, false, false, true))

            if (fullInvisTicks > 0) {
                val syncPayload = ShadowStealthSyncPayload(player.id, fullInvisTicks)
                ServerPlayNetworking.send(player, syncPayload)
                for (tracker in PlayerLookup.tracking(player)) {
                    ServerPlayNetworking.send(tracker, syncPayload)
                }
            }

            level.sendParticles(ParticleTypes.LARGE_SMOKE, player.x, player.y + 1.0, player.z, 35, 0.4, 0.6, 0.4, 0.05)
            level.sendParticles(ParticleTypes.SOUL, player.x, player.y + 1.0, player.z, 20, 0.3, 0.5, 0.3, 0.04)
            level.playSound(null, player.x, player.y, player.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.6f)

            if (cooldownTicks > 0) {
                player.cooldowns.addCooldown(stack, cooldownTicks)
            }

            if (cfg.shadowBladeDurabilityCost > 0) {
                val slot = if (hand == InteractionHand.MAIN_HAND) EquipmentSlot.MAINHAND else EquipmentSlot.OFFHAND
                stack.hurtAndBreak(cfg.shadowBladeDurabilityCost, player, slot)
            }

            return true
        }
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)
        if (!level.isClientSide && player is ServerPlayer) {
            activate(player, stack, hand)
        }
        return InteractionResult.SUCCESS
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        val cfg = ModConfig.data
        tooltipAdder.accept(Component.literal("§5Способность (ПКМ / бинд):"))
        tooltipAdder.accept(Component.literal("§7• Полная невидимость (без брони) на §f${cfg.shadowBladeFullInvisibilitySeconds} сек."))
        tooltipAdder.accept(Component.literal("§7• Эффект невидимости на §f${cfg.shadowBladeInvisibilitySeconds} сек."))
        tooltipAdder.accept(Component.literal("§7• Скорость §f${toRoman(cfg.shadowBladeSpeedLevel)} §7на §f${cfg.shadowBladeSpeedSeconds} сек."))
        tooltipAdder.accept(Component.literal("§8Перезарядка: ${cfg.shadowBladeCooldownSeconds} сек."))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }

    private fun toRoman(num: Int): String = when (num) {
        1 -> "I"
        2 -> "II"
        3 -> "III"
        4 -> "IV"
        5 -> "V"
        else -> num.toString()
    }
}
