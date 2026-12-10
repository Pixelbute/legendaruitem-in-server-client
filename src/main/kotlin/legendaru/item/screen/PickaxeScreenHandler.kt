package legendaru.item.screen

import legendaru.item.item.DrillUpgradeItem
import net.minecraft.core.NonNullList
import net.minecraft.core.component.DataComponents
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ClickType
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemContainerContents

class PickaxeScreenHandler(
    syncId: Int,
    playerInventory: Inventory,
    private val pickaxeStack: ItemStack = playerInventory.selectedItem
) : AbstractContainerMenu(ModScreenHandlers.PICKAXE_MENU, syncId) {

    private val upgradeContainer = object : SimpleContainer(3) {
        override fun setChanged() {
            super.setChanged()
            saveToPickaxe()
        }
    }

    init {
        val contents = pickaxeStack.get(DataComponents.CONTAINER)
        if (contents != null) {
            val items = NonNullList.withSize(3, ItemStack.EMPTY)
            contents.copyInto(items)
            for (i in 0 until 3) {
                upgradeContainer.setItem(i, items[i])
            }
        }

        for (i in 0 until 3) {
            addSlot(object : Slot(upgradeContainer, i, 62 + i * 18, 20) {
                override fun mayPlace(stack: ItemStack): Boolean {
                    return stack.item is DrillUpgradeItem
                }
            })
        }

        for (row in 0 until 3) {
            for (col in 0 until 9) {
                addSlot(Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 51 + row * 18))
            }
        }

        for (col in 0 until 9) {
            addSlot(Slot(playerInventory, col, 8 + col * 18, 109))
        }
    }

    private fun saveToPickaxe() {
        if (!pickaxeStack.isEmpty) {
            val list = NonNullList.withSize(3, ItemStack.EMPTY)
            for (i in 0 until 3) {
                list[i] = upgradeContainer.getItem(i)
            }
            pickaxeStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list))
        }
    }

    override fun clicked(slotId: Int, button: Int, clickType: ClickType, player: Player) {
        if (slotId >= 0 && getSlot(slotId).item === pickaxeStack) return
        super.clicked(slotId, button, clickType, player)
    }

    override fun quickMoveStack(player: Player, index: Int): ItemStack {
        var newStack = ItemStack.EMPTY
        val slot = slots[index]
        if (slot.hasItem()) {
            val originalStack = slot.item
            newStack = originalStack.copy()
            if (index < 3) {
                if (!moveItemStackTo(originalStack, 3, slots.size, true)) return ItemStack.EMPTY
            } else if (!moveItemStackTo(originalStack, 0, 3, false)) {
                return ItemStack.EMPTY
            }

            if (originalStack.isEmpty) slot.setByPlayer(ItemStack.EMPTY)
            else slot.setChanged()
        }
        return newStack
    }

    override fun stillValid(player: Player): Boolean =
        !pickaxeStack.isEmpty && player.mainHandItem === pickaxeStack
}
