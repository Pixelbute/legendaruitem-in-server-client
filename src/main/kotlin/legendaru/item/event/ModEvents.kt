package legendaru.item.event

import legendaru.item.world.SculkCrossbowSavedData
import legendaru.item.world.DragonKatanaSavedData
import net.minecraft.world.entity.monster.warden.Warden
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
import legendaru.item.config.ModConfig
import net.fabricmc.fabric.api.event.player.AttackEntityCallback
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.Items
import net.minecraft.world.item.MaceItem

object ModEvents {
    fun register() {
        ServerLivingEntityEvents.AFTER_DEATH.register { entity, _ ->
            if (entity is ServerPlayer && entity.maxHealth > 2.0f) {
                HeartItem.updatePlayerHealthModifier(entity, -2.0)
                entity.drop(ItemStack(ModItems.HEART), true, false)
                entity.sendSystemMessage(Component.literal("§cВы потеряли 1 сердце!"))
                AttackEntityCallback.EVENT.register { player, world, hand, _, _ ->
                    val stack = player.getItemInHand(hand)
                    if (stack.`is`(Items.MACE)) {
                        val cooldownSeconds = ModConfig.data.maceCooldownSeconds
                        if (cooldownSeconds > 0) {
                            // Если булава на перезарядке — не даём ударить
                            if (player.cooldowns.isOnCooldown(stack)) {
                                return@register InteractionResult.FAIL
                            }

                            // Проверяем условие срабатывания (любой удар или только в падении > 1.5 блока)
                            val shouldTrigger = if (ModConfig.data.maceCooldownOnlyOnSmash) {
                                MaceItem.canSmashAttack(player)
                            } else {
                                true
                            }

                            if (shouldTrigger && !world.isClientSide && !player.abilities.instabuild) {
                                player.cooldowns.addCooldown(stack, cooldownSeconds * 20)
                            }
                        }
                    }
                    InteractionResult.PASS
                }
            }
            var dragonEggCheckTick = 0
            ServerTickEvents.END_SERVER_TICK.register { server ->
                dragonEggCheckTick++
                if (dragonEggCheckTick < 10) return@register
                dragonEggCheckTick = 0

                // Если катана уже была выдана в этом мире — сразу выходим
                if (DragonKatanaSavedData.get(server).claimed) return@register

                for (player in server.playerList.players) {
                    if (player.inventory.contains(ItemStack(Items.DRAGON_EGG))) {
                        if (DragonKatanaSavedData.tryClaim(server)) {
                            val katana = ItemStack(ModItems.DRAGON_KATANA)
                            if (!player.inventory.add(katana)) {
                                player.drop(katana, false)
                            }

                            player.level().playSound(
                                null, player.x, player.y, player.z,
                                SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.0f, 1.0f
                            )

                            server.playerList.broadcastSystemMessage(
                                Component.literal("§5[Легенда] §dИгрок §f${player.name.string} §dпервым завладел Яйцом Дракона и получил §5Катану Дракона§d!"),
                                false
                            )
                            break
                        }
                    }
                }
            }
            ServerLivingEntityEvents.AFTER_DEATH.register { entity, damageSource ->
                val level = entity.level()
                if (entity is Warden && level is ServerLevel) {
                    val killer = damageSource.entity as? ServerPlayer
                    if (killer != null && SculkCrossbowSavedData.tryClaim(level.server)) {
                        // Дропаем Скалк-арбалет на месте смерти Вардена
                        entity.spawnAtLocation(level, ItemStack(ModItems.SCULK_CROSSBOW))

                        level.playSound(
                            null, entity.x, entity.y, entity.z,
                            SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.5f, 0.8f
                        )

                        level.server.playerList.broadcastSystemMessage(
                            Component.literal("§3[Легенда] §bИгрок §f${killer.name.string} §bпервым одолел Хранителя и выбил §3Скалк-арбалет§b!"),
                            false
                        )
                    }
                }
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
