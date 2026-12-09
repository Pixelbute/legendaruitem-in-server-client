package legendaru.item.item

import legendaru.item.Legendaruitem
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Item
import net.minecraft.world.item.Rarity

object ModItems {
    val HEART_KEY: ResourceKey<Item> = ResourceKey.create(
        Registries.ITEM,
        Legendaruitem.id("heart")
    )

    val HEART: Item = Registry.register(
        BuiltInRegistries.ITEM,
        HEART_KEY,
        HeartItem(
            Item.Properties()
                .setId(HEART_KEY)
                .rarity(Rarity.EPIC) // Фиолетовое название
                .fireResistant()     // Не горит в лаве
                .stacksTo(16)
        )
    )

    fun register() {
        // Добавляем сердце во вкладку "Ингредиенты" в креативе
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register { entries ->
            entries.accept(HEART)
        }
    }
}
