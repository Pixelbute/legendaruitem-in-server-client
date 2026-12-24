package legendaru.item.event

import legendaru.item.item.QuantumManager
import legendaru.item.world.QuantumSavedData
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack

object QuantumEvents {

    fun register() {
        ServerTickEvents.END_SERVER_TICK.register { server ->
            tickQuantumSync(server)
        }
    }

    private fun tickQuantumSync(server: MinecraftServer) {
        val data = QuantumSavedData.get(server)
        // Если в мире нет ни одного квантового канала — ничего не делаем (0 нагрузки на TPS)
        if (data.channels.isEmpty()) return

        for (player in server.playerList.players) {
            syncPlayerInventory(server, player, data)
        }
    }

    private fun syncPlayerInventory(
        server: MinecraftServer,
        player: ServerPlayer,
        data: QuantumSavedData
    ) {
        val inv = player.inventory
        var inventoryChanged = false

        // 1. Проверяем все слоты игрока (основной инвентарь, хотбар, броня, левая рука)
        for (slotIndex in 0 until inv.containerSize) {
            val stack = inv.getItem(slotIndex)
            val linkId = QuantumManager.getLinkId(stack) ?: continue
            val reference = data.getReference(linkId)

            if (reference == null || reference.isEmpty) {
                // Второй экземпляр был полностью потрачен (количество стало 0 или сломался)
                inv.setItem(slotIndex, ItemStack.EMPTY)
                inventoryChanged = true
            } else if (!ItemStack.matches(stack, reference)) {
                // Стек у игрока изменился (игрок поставил блок, выстрелил, съел, потратил прочность)
                // Обновляем эталон в SavedData под новое состояние этого стека
                data.updateChannel(linkId, stack)
            }
        }

        // 2. Второй проход по инвентарю игрока на случай, если у ОДНОГО игрока лежат ОБЕ запутанные стопки
        for (slotIndex in 0 until inv.containerSize) {
            val stack = inv.getItem(slotIndex)
            val linkId = QuantumManager.getLinkId(stack) ?: continue
            val reference = data.getReference(linkId)

            if (reference == null || reference.isEmpty) {
                inv.setItem(slotIndex, ItemStack.EMPTY)
                inventoryChanged = true
            } else if (!ItemStack.matches(stack, reference)) {
                inv.setItem(slotIndex, reference.copy())
                inventoryChanged = true
            }
        }

        // 3. Если у игрока сейчас открыто внешнее хранилище (сундук, бочка, шалкер) — синхронизируем его слоты
        if (player.containerMenu !== player.inventoryMenu) {
            QuantumManager.syncMenu(server, player.containerMenu)
        }

        if (inventoryChanged) {
            player.inventoryMenu.broadcastChanges()
        }
    }
}
