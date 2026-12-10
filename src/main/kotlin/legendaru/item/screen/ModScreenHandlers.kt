package legendaru.item.screen

import legendaru.item.Legendaruitem
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.flag.FeatureFlags
import net.minecraft.world.inventory.MenuType

object ModScreenHandlers {
    val PICKAXE_MENU: MenuType<PickaxeScreenHandler> = Registry.register(
        BuiltInRegistries.MENU,
        Legendaruitem.id("pickaxe_menu"),
        MenuType(::PickaxeScreenHandler, FeatureFlags.VANILLA_SET)
    )

    fun register() {}
}
