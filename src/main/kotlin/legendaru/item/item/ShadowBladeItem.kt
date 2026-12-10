package legendaru.item.item

import legendaru.item.config.ModConfig
import legendaru.item.network.ShadowStealthSyncPayload
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import java.util.function.Consumer

class ShadowBladeItem(properties: Properties) : Item(properties) {

    companion object {
        fun activate(player: ServerPlayer, stack: ItemStack, hand: InteractionHand) {
            if (player.cooldowns.isOnCooldown(stack)) {
                player.displayClientMessage(Component.literal("§cСпособность ещё перезаряжается!"), true)
                return
            }

            val level = player.level() as ServerLevel
            val cfg = ModConfig.data

            val invisTicks = (cfg.shadowBladeInvisibilitySeconds.coerceAtLeast(1)) * 20
            val speedTicks = (cfg.shadowBladeSpeedSeconds.coerceAtLeast(1)) * 20
            val speedAmplifier = (cfg.shadowBladeSpeedLevel - 1).coerceAtLeast(0)
            val jumpTicks = (cfg.shadowBladeJumpBoostSeconds.coerceAtLeast(1)) * 20
            val jumpAmplifier = (cfg.shadowBladeJumpBoostLevel - 1).coerceAtLeast(0)
            val cooldownTicks = (cfg.shadowBladeCooldownSeconds.coerceAtLeast(0)) * 20

            player.addEffect(MobEffectInstance(MobEffects.INVISIBILITY, invisTicks, 0, false, false, true))
            player.addEffect(MobEffectInstance(MobEffects.SPEED, speedTicks, speedAmplifier, false, false, true))
            player.addEffect(MobEffectInstance(MobEffects.JUMP_BOOST, jumpTicks, jumpAmplifier, false, false, true))

            for (other in level.players()) {
                ServerPlayNetworking.send(other, ShadowStealthSyncPayload(player.id, invisTicks))
            }

            if (cooldownTicks > 0) {
                player.cooldowns.addCooldown(stack, cooldownTicks)
            }

            if (cfg.shadowBladeDurabilityCost > 0) {
                val slot = if (hand == InteractionHand.MAIN_HAND) EquipmentSlot.MAINHAND else EquipmentSlot.OFFHAND
                stack.hurtAndBreak(cfg.shadowBladeDurabilityCost, player, slot)
            }

            level.sendParticles(
                ParticleTypes.LARGE_SMOKE,
                player.x, player.y + 1.0, player.z,
                35, 0.4, 0.6, 0.4, 0.05
            )
            level.playSound(
                null, player.x, player.y, player.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.6f
            )

            player.displayClientMessage(Component.literal("§8Вы растворились в тени!"), true)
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
        tooltipAdder.accept(Component.literal("§5Легендарное оружие"))
        tooltipAdder.accept(
            Component.literal(
                "§7Невидимость §8(${cfg.shadowBladeInvisibilitySeconds}с)§7, Скорость ${cfg.shadowBladeSpeedLevel} §b(${cfg.shadowBladeSpeedSeconds}с)§7, Прыгучесть ${cfg.shadowBladeJumpBoostLevel} §a(${cfg.shadowBladeJumpBoostSeconds}с)"
            )
        )
        tooltipAdder.accept(Component.literal("§8Активация: клавиша способности (по умолчанию ПКМ)"))
        tooltipAdder.accept(Component.literal("§8Перезарядка: ${cfg.shadowBladeCooldownSeconds} сек."))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
