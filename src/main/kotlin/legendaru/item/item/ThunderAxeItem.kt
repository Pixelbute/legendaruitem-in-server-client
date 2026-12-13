package legendaru.item.item

import legendaru.item.config.ModConfig
import legendaru.item.entity.ThunderAxeEntity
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
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import java.util.function.Consumer

class ThunderAxeItem(properties: Properties) : Item(properties) {

    override fun inventoryTick(stack: ItemStack, level: ServerLevel, entity: Entity, slot: EquipmentSlot?) {
        super.inventoryTick(stack, level, entity, slot)

        if (entity is LivingEntity && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)) {
            val current = entity.getEffect(MobEffects.REGENERATION)
            if (current == null || current.amplifier in 0..8 || current.duration in 0..25) {
                entity.addEffect(
                    MobEffectInstance(MobEffects.REGENERATION, 40, 9, true, false, true)
                )
            }
        }
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)

        if (!level.isClientSide && level is ServerLevel) {
            val cfg = ModConfig.data
            val cooldownTicks = cfg.thunderAxeCooldownSeconds.coerceAtLeast(0) * 20

            val projectile = ThunderAxeEntity(level, player, stack.copy())
            projectile.shootFromRotation(player, player.xRot, player.yRot, 0.0f, 2.5f, 0.5f)
            level.addFreshEntity(projectile)

            level.playSound(
                null, player.x, player.y, player.z,
                SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0f, 0.9f
            )

            if (cooldownTicks != 0) {
                player.cooldowns.addCooldown(stack, cooldownTicks)
            }

            if (!player.abilities.instabuild) {
                stack.shrink(1)
            }
        }

        return InteractionResult.SUCCESS
    }

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity, attacker: LivingEntity) {
        val level = attacker.level()
        if (!level.isClientSide && level is ServerLevel && ModConfig.data.thunderAxeStrikeOnHit) {
            spawnLightning(level, target.position(), attacker as? ServerPlayer)
        }
        super.hurtEnemy(stack, target, attacker)
    }

    private fun spawnLightning(level: ServerLevel, pos: Vec3, cause: ServerPlayer?) {
        val bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED) ?: return
        bolt.snapTo(pos.x, pos.y, pos.z)
        if (cause != null) {
            bolt.cause = cause
        }
        level.addFreshEntity(bolt)

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 1.0, pos.z, 30, 0.5, 0.8, 0.5, 0.1)
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.WEATHER, 1.0f, 1.0f)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        val cfg = ModConfig.data
        tooltipAdder.accept(Component.literal("§6Артефакт Оператора"))
        tooltipAdder.accept(Component.literal("§7В руке: §c+10 сердец §7и §dРегенерация X"))
        tooltipAdder.accept(Component.literal("§7ПКМ: §eМетнуть секиру §7(бьёт молнией и втыкается в блок)"))
        tooltipAdder.accept(Component.literal("§7Клавиша F8: §eПризвать обратно §7(крушит блоки и врагов на пути)"))
        if (cfg.thunderAxeStrikeOnHit) {
            tooltipAdder.accept(Component.literal("§7Удар: §eУдар молнией по врагу"))
        }
        tooltipAdder.accept(Component.literal("§8Перезарядка: ${cfg.thunderAxeCooldownSeconds} сек."))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
