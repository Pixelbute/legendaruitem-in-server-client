package legendaru.item.item

import legendaru.item.world.QuantumSavedData
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.ComparatorBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.properties.ComparatorMode
import java.util.UUID

object QuantumManager {
    private const val TAG_KEY = "QuantumLinkId"

    @JvmStatic
    fun getLinkId(stack: ItemStack): UUID? {
        if (stack.isEmpty) return null
        val customData = stack.get(DataComponents.CUSTOM_DATA) ?: return null
        val str = customData.copyTag().getStringOr(TAG_KEY, "")
        return if (str.isNotEmpty()) UUID.fromString(str) else null
    }

    @JvmStatic
    fun setLinkId(stack: ItemStack, uuid: UUID) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack) { tag ->
            tag.putString(TAG_KEY, uuid.toString())
        }
    }

    /**
     * Проверяет, построен ли рядом с контейнером компактный узел сапрессора:
     * Компаратор (желательно в режиме вычитания) + Блок редстоуна + минимум 3 энергорельсы/активирующие рельсы
     */
    @JvmStatic
    fun isSuppressorBuiltNear(level: ServerLevel, containerPos: BlockPos): Boolean {
        var hasComparator = false
        var hasRedstoneBlock = false
        var poweredRailsCount = 0

        for (dx in -3..3) {
            for (dy in -2..2) {
                for (dz in -3..3) {
                    val pos = containerPos.offset(dx, dy, dz)
                    val state = level.getBlockState(pos)

                    if (state.`is`(Blocks.COMPARATOR)) {
                        // Проверяем, что компаратор стоит вплотную или в 1 блоке от хранилища
                        if (pos.distManhattan(containerPos) <= 2) {
                            hasComparator = true
                        }
                    } else if (state.`is`(Blocks.REDSTONE_BLOCK)) {
                        hasRedstoneBlock = true
                    } else if (state.`is`(Blocks.POWERED_RAIL) || state.`is`(Blocks.ACTIVATOR_RAIL)) {
                        poweredRailsCount++
                    }
                }
            }
        }

        return hasComparator && hasRedstoneBlock && poweredRailsCount >= 3
    }

    @JvmStatic
    fun getContainerPos(container: Container): BlockPos? {
        return if (container is BlockEntity) container.blockPos else null
    }

    /**
     * Проверяет, изменился ли квантовый предмет после клика в меню, и обновляет эталон
     */
    @JvmStatic
    fun onSlotModified(server: MinecraftServer, stack: ItemStack) {
        val uuid = getLinkId(stack) ?: return
        val data = QuantumSavedData.get(server)
        val ref = data.getReference(uuid) ?: return

        if (!ItemStack.matches(stack, ref)) {
            data.updateChannel(uuid, stack)
        }
    }

    /**
     * Подтягивает все слоты в открытом меню к эталону из SavedData
     */
    @JvmStatic
    fun syncMenu(server: MinecraftServer, menu: AbstractContainerMenu) {
        val data = QuantumSavedData.get(server)
        for (slot in menu.slots) {
            val stack = slot.item
            val uuid = getLinkId(stack) ?: continue
            val ref = data.getReference(uuid)

            if (ref == null || ref.isEmpty) {
                slot.set(ItemStack.EMPTY)
            } else if (!ItemStack.matches(stack, ref)) {
                slot.set(ref.copy())
            }
        }
    }
}
