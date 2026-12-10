package legendaru.item.item

import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import java.util.function.Consumer

class DrillUpgradeItem(
    val radius: Int, // 1 = 3x3, 2 = 5x5, 3 = 7x7, 4 = 9x9
    properties: Properties
) : Item(properties) {

    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag
    ) {
        val size = radius.coerceIn(1, 4) * 2 + 1
        tooltipAdder.accept(Component.literal("§bМодуль расширения бура"))
        tooltipAdder.accept(Component.literal("§7Увеличивает область копания до §e${size}×${size}§7."))
        tooltipAdder.accept(Component.literal("§8Вставьте в слот Плавильной кирки (Shift + ПКМ)"))
        super.appendHoverText(stack, context, display, tooltipAdder, flag)
    }
}
