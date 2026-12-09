package legendaru.item.event

import legendaru.item.item.HeartItem
import legendaru.item.item.ModItems
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

object ModEvents {
    fun register() {
        // 1. Выпадение сердца и снятие 2 HP при убийстве игрока другим игроком
        ServerLivingEntityEvents.AFTER_DEATH.register { entity, _ ->
            if (entity is ServerPlayer) {
                if (entity.maxHealth > 2.0f) {
                    HeartItem.updatePlayerHealthModifier(entity, -2.0)
                    entity.drop(ItemStack(ModItems.HEART), true, false)
                    entity.sendSystemMessage(Component.literal("§cВы потеряли 1 сердце!"))
                }
            }
        }

        // 2. Сохранение модификатора здоровья после возрождения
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
    }
}
