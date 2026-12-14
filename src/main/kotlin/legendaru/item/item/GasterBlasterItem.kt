package legendaru.item.item

import legendaru.item.config.ModConfig
import legendaru.item.entity.GasterBlasterEntity
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import java.util.function.Consumer
import kotlin.math.cos
import kotlin.math.sin

class GasterBlasterItem(properties: Properties) : Item(properties) {

    companion object {
        private const val TAG_REMAINING_SPAWNS = "BlasterRemainingSpawns"
        private const val TAG_NEXT_SPAWN_TICK = "BlasterNextSpawnTick"
        private const val SPAWN_INTERVAL_TICKS = 4
    }

    override fun inventoryTick(stack: ItemStack, level: ServerLevel, entity: Entity, slot: EquipmentSlot?) {
        super.inventoryTick(stack, level, entity, slot)

        if (entity is LivingEntity && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)) {
            // Обездвиживаем игрока БЕЗ эффекта Замедления, чтобы камера не приближала (FOV не менялся)
            entity.setDeltaMovement(0.0, entity.deltaMovement.y.coerceAtMost(0.0), 0.0)
            entity.hurtMarked = true

            if (entity is ServerPlayer) {
                val customData = stack.get(DataComponents.CUSTOM_DATA)
                val tag = customData?.copyTag()
                val remaining = tag?.getIntOr(TAG_REMAINING_SPAWNS, 0) ?: 0

                if (remaining in 1..5) {
                    val nextTick = tag?.getLongOr(TAG_NEXT_SPAWN_TICK, 0L) ?: 0L
                    if (level.gameTime >= nextTick) {
                        val spawnIndex = 5 - remaining
                        spawnBlasterAtSlot(level, entity, spawnIndex)

                        val newRemaining = remaining - 1
                        CustomData.update(DataComponents.CUSTOM_DATA, stack) { t: CompoundTag ->
                            t.putInt(TAG_REMAINING_SPAWNS, newRemaining)
                            t.putLong(TAG_NEXT_SPAWN_TICK, level.gameTime + SPAWN_INTERVAL_TICKS)
                        }
                    }
                }
            }
        }
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)

        if (!level.isClientSide && level is ServerLevel && player is ServerPlayer) {
            val cfg = ModConfig.data
            val cooldownTicks = cfg.gasterBlasterCooldownSeconds.coerceAtLeast(1) * 20

            spawnBlasterAtSlot(level, player, 0)

            CustomData.update(DataComponents.CUSTOM_DATA, stack) { tag: CompoundTag ->
                tag.putInt(TAG_REMAINING_SPAWNS, 4)
                tag.putLong(TAG_NEXT_SPAWN_TICK, level.gameTime + SPAWN_INTERVAL_TICKS)
            }

            player.cooldowns.addCooldown(stack, cooldownTicks)

            if (cfg.gasterBlasterDurabilityCost != 0 && !player.abilities.instabuild) {
                val slot = if (hand == InteractionHand.MAIN_HAND) EquipmentSlot.MAINHAND else EquipmentSlot.OFFHAND
                stack.hurtAndBreak(cfg.gasterBlasterDurabilityCost, player, slot)
            }
        }

        return InteractionResult.SUCCESS
    }

    /**
     * Позиции 5 бластеров на комфортном расстоянии (до 3.8 блоков) от игрока:
     * 0 — справа (нижний уровень)
     * 1 — слева (нижний уровень)
     * 2 — справа (второй уровень, выше)
     * 3 — слева (второй уровень, выше)
     * 4 — сверху над головой
     */
    private fun spawnBlasterAtSlot(level: ServerLevel, player: ServerPlayer, index: Int) {
        val bodyYawRad = Math.toRadians(player.yBodyRot.toDouble())
        val forward = Vec3(-sin(bodyYawRad), 0.0, cos(bodyYawRad)).normalize()
        val right = Vec3(-forward.z, 0.0, forward.x)

        val feetPos = player.position()
        val rawPos: Vec3 = when (index) {
            0 -> feetPos.add(right.scale(2.6)).add(0.0, 0.8, 0.0)     // 1. справа (нижний)
            1 -> feetPos.add(right.scale(-2.6)).add(0.0, 0.8, 0.0)    // 2. слева (нижний)
            2 -> feetPos.add(right.scale(2.4)).add(0.0, 2.2, 0.0)     // 3. справа (второй)
            3 -> feetPos.add(right.scale(-2.4)).add(0.0, 2.2, 0.0)    // 4. слева (второй)
            else -> feetPos.add(0.0, 3.5, 0.0)                        // 5. сверху над головой
        }

        val eyePos = player.eyePosition
        val offset = rawPos.subtract(eyePos)
        val clampedOffset = if (offset.length() > 3.8) offset.normalize().scale(3.8) else offset
        val targetPos = eyePos.add(clampedOffset)

        val hit = level.clip(ClipContext(eyePos, targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
        val safeSpawnPos = if (hit.type == HitResult.Type.BLOCK) {
            hit.location.subtract(clampedOffset.normalize().scale(0.35))
        } else {
            targetPos
        }

        val blaster = GasterBlasterEntity(level, player, safeSpawnPos)
        level.addFreshEntity(blaster)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        val cfg = ModConfig.data
        val perBlaster = String.format("%.1f", cfg.gasterBlasterDamage / 5.0)
        tooltipAdder.accept(Component.literal("§fПризывное оружие Санса"))
        tooltipAdder.accept(Component.literal("§7ПКМ: §fЗалп из 5 Гастер-Бластеров вокруг владельца"))
        tooltipAdder.accept(Component.literal("§7Урон: §c${cfg.gasterBlasterDamage.toInt()} ХП §7(по §c$perBlaster ХП §7с бластера) + §5Карма"))
        tooltipAdder.accept(Component.literal("§7Дальность луча: §f${cfg.gasterBlasterRange.toInt()} блоков"))
        tooltipAdder.accept(Component.literal("§8Перезарядка: ${cfg.gasterBlasterCooldownSeconds} сек."))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
