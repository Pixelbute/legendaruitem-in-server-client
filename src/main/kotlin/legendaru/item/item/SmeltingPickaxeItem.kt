package legendaru.item.item

import legendaru.item.config.ModConfig
import legendaru.item.screen.PickaxeScreenHandler
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.SimpleMenuProvider
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.CustomModelData
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.HitResult
import java.util.function.Consumer

class SmeltingPickaxeItem(properties: Properties) : Item(properties) {

    companion object {
        private const val TAG_CHARGE = "LavaCharge"

        fun getMaxCharge(): Int = ModConfig.data.smeltsPerLavaBucket * ModConfig.data.maxLavaBuckets

        fun getCharge(stack: ItemStack): Int {
            val customData = stack.get(DataComponents.CUSTOM_DATA) ?: return 0
            return customData.copyTag().getIntOr(TAG_CHARGE, 0)
        }

        fun setCharge(stack: ItemStack, amount: Int) {
            val max = getMaxCharge().coerceAtLeast(0)
            val clamped = amount.coerceIn(0, max)
            CustomData.update(DataComponents.CUSTOM_DATA, stack) { tag: CompoundTag ->
                tag.putInt(TAG_CHARGE, clamped)
            }

            val stage = when {
                clamped <= 0 -> 0.0f
                clamped <= ModConfig.data.smeltsPerLavaBucket -> 1.0f
                else -> 2.0f
            }

            stack.set(
                DataComponents.CUSTOM_MODEL_DATA,
                CustomModelData(listOf(stage), emptyList(), emptyList(), emptyList())
            )
        }
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)

        // Shift + ПКМ открывает инвентарь улучшений кирки
        if (player.isShiftKeyDown) {
            if (!level.isClientSide && player is ServerPlayer) {
                player.openMenu(
                    SimpleMenuProvider(
                        { syncId, inv, _ -> PickaxeScreenHandler(syncId, inv, stack) },
                        Component.literal("Улучшения кирки")
                    )
                )
            }
            return InteractionResult.SUCCESS
        }

        // Обычный ПКМ по лаве заправляет кирку
        val hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)

        if (hitResult.type == HitResult.Type.BLOCK) {
            val pos = hitResult.blockPos
            val state = level.getBlockState(pos)

            if (state.`is`(Blocks.LAVA) && state.fluidState.isSource) {
                val currentCharge = getCharge(stack)
                val maxCharge = getMaxCharge()
                val perBucket = ModConfig.data.smeltsPerLavaBucket

                if (currentCharge + perBucket <= maxCharge) {
                    if (!level.isClientSide) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11)
                        setCharge(stack, currentCharge + perBucket)

                        level.playSound(
                            null, pos,
                            SoundEvents.BUCKET_FILL_LAVA, SoundSource.PLAYERS, 1.0f, 1.0f
                        )
                        player.displayClientMessage(
                            Component.literal("§6Кирка заправлена! Заряд: ${getCharge(stack)} / $maxCharge"),
                            true
                        )
                    }
                    return InteractionResult.SUCCESS
                } else {
                    if (!level.isClientSide) {
                        player.displayClientMessage(Component.literal("§cБак кирки уже полон!"), true)
                    }
                    return InteractionResult.FAIL
                }
            }
        }

        return super.use(level, player, hand)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        val current = getCharge(stack)
        val max = getMaxCharge()
        val buckets = String.format("%.1f", current.toDouble() / ModConfig.data.smeltsPerLavaBucket)

        tooltipAdder.accept(Component.literal("§6Автоплавка: §e$current / $max §7($buckets / ${ModConfig.data.maxLavaBuckets} вёдер)"))
        tooltipAdder.accept(Component.literal("§7ПКМ по источнику лавы для заправки"))
        tooltipAdder.accept(Component.literal("§8Shift + ПКМ — открыть слоты улучшений"))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
