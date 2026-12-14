package legendaru.item.event

import legendaru.item.item.DrillUpgradeItem
import legendaru.item.item.HeartItem
import legendaru.item.item.ModItems
import legendaru.item.item.SmeltingPickaxeItem
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.item.crafting.SingleRecipeInput
import net.minecraft.world.level.block.Block
import org.spongepowered.asm.mixin.injection.selectors.ElementNode.listOf

object ModEvents {
    fun register() {
        ServerLivingEntityEvents.AFTER_DEATH.register { entity, _ ->
            if (entity is ServerPlayer && entity.maxHealth > 2.0f) {
                HeartItem.updatePlayerHealthModifier(entity, -2.0)
                entity.drop(ItemStack(ModItems.HEART), true, false)
                entity.sendSystemMessage(Component.literal("§cВы потеряли 1 сердце!"))
            }
        }

        // Определяем координаты ближайшего к спавну Древнего города при запуске сервера/мира
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register { server ->
            legendaru.item.world.SoulLimitSavedData.get(server)
        }

        // Добавляем единственную в мире Душу в центральный сундук (с зачарованным яблоком) ближайшего к спавну Древнего города
        net.fabricmc.fabric.api.loot.v3.LootTableEvents.MODIFY_DROPS.register { key, context, drops ->
            val tableId = key.unwrapKey().orElse(null)?.location()?.toString()
            if (tableId == "minecraft:chests/ancient_city_ice_box") {
                val server = context.level.server
                val origin = context.getOptionalParameter(
                    net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN
                )
                val chestPos = if (origin != null) {
                    BlockPos.containing(origin)
                } else {
                    server.overworld().respawnData.pos()
                }

                if (legendaru.item.world.SoulLimitSavedData.tryClaimUniqueSoulAt(server, chestPos)) {
                    drops.add(ItemStack(ModItems.SOUL, 1))
                }
            }
        }

        ServerPlayerEvents.COPY_FROM.register { oldPlayer, newPlayer, _ ->
            val oldAttr = oldPlayer.getAttribute(Attributes.MAX_HEALTH)
            val newAttr = newPlayer.getAttribute(Attributes.MAX_HEALTH)

            if (oldAttr != null && newAttr != null) {
                val modifier = oldAttr.getModifier(HeartItem.LIFESTEAL_MODIFIER_ID)
                if (modifier != null) {
                    newAttr.addPermanentModifier(modifier)
                    newPlayer.health = newPlayer.maxHealth
                }
            }
        }

        var isBreakingArea = false

        PlayerBlockBreakEvents.BEFORE.register { world, player, pos, state, blockEntity ->
            if (isBreakingArea) return@register true

            if (world is ServerLevel && !player.abilities.instabuild) {
                val stack = player.mainHandItem
                if (stack.item is SmeltingPickaxeItem) {
                    val contents = stack.get(DataComponents.CONTAINER)
                    var radius = 0
                    contents?.nonEmptyStream()?.forEach { upgradeStack ->
                        val item = upgradeStack.item
                        if (item is DrillUpgradeItem && item.radius > radius) {
                            radius = item.radius
                        }
                    }
                    radius = radius.coerceAtMost(4)

                    val blocksToBreak = if (radius > 0 && !player.isShiftKeyDown) {
                        getAreaPositions(player, pos, radius)
                    } else {
                        listOf(pos)
                    }

                    var remainingCharge = SmeltingPickaxeItem.getCharge(stack)
                    var smeltedCount = 0

                    isBreakingArea = true
                    try {
                        for (targetPos in blocksToBreak) {
                            val targetState = world.getBlockState(targetPos)
                            if (targetState.isAir || targetState.getDestroySpeed(world, targetPos) < 0) continue
                            if (targetPos != pos && !stack.isCorrectToolForDrops(targetState)) continue

                            val targetEntity = world.getBlockEntity(targetPos)
                            val drops = Block.getDrops(targetState, world, targetPos, targetEntity, player, stack)

                            val finalDrops = drops.map { drop ->
                                if (remainingCharge > 0) {
                                    val recipeInput = SingleRecipeInput(drop)
                                    val recipeOpt = world.recipeAccess().getRecipeFor(RecipeType.SMELTING, recipeInput, world)
                                    if (recipeOpt.isPresent) {
                                        val result = recipeOpt.get().value().assemble(recipeInput, world.registryAccess())
                                        if (!result.isEmpty) {
                                            result.count = drop.count
                                            remainingCharge--
                                            smeltedCount++
                                            return@map result
                                        }
                                    }
                                }
                                drop
                            }

                            world.destroyBlock(targetPos, false, player)
                            finalDrops.forEach { Block.popResource(world, targetPos, it) }
                            stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND)
                            if (stack.isEmpty) break
                        }
                    } finally {
                        isBreakingArea = false
                    }

                    if (smeltedCount > 0) {
                        SmeltingPickaxeItem.setCharge(stack, remainingCharge)
                        world.sendParticles(ParticleTypes.FLAME, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5, 12, 0.4, 0.4, 0.4, 0.02)
                        world.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.5f)
                    }

                    return@register false
                }
            }
            true
        }
    }

    private fun getAreaPositions(player: Player, center: BlockPos, radius: Int): List<BlockPos> {
        val result = mutableListOf<BlockPos>()
        val pitch = player.xRot

        if (pitch > 50f || pitch < -50f) {
            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    result.add(center.offset(dx, 0, dz))
                }
            }
        } else {
            val dir = player.direction
            for (dy in -radius..radius) {
                for (d in -radius..radius) {
                    val target = when (dir.axis) {
                        Direction.Axis.X -> center.offset(0, dy, d)
                        else -> center.offset(d, dy, 0)
                    }
                    result.add(target)
                }
            }
        }
        return result
    }
}
