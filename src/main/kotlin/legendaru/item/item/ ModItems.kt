package legendaru.item.item

import legendaru.item.Legendaruitem
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.util.Unit
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Item
import net.minecraft.world.item.Rarity
import net.minecraft.world.item.ToolMaterial
import net.minecraft.world.item.component.ChargedProjectiles
import net.minecraft.world.item.component.ItemAttributeModifiers

object ModItems {
    val HEART_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("heart"))
    val HEART: Item = Registry.register(
        BuiltInRegistries.ITEM,
        HEART_KEY,
        HeartItem(Item.Properties().setId(HEART_KEY).rarity(Rarity.EPIC).fireResistant().stacksTo(16))
    )

    val ARTIFICIAL_HEART_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("artificial_heart"))
    val ARTIFICIAL_HEART: Item = Registry.register(
        BuiltInRegistries.ITEM,
        ARTIFICIAL_HEART_KEY,
        ArtificialHeartItem(Item.Properties().setId(ARTIFICIAL_HEART_KEY).rarity(Rarity.RARE).fireResistant().stacksTo(16))
    )

    val SOUL_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("soul"))
    val SOUL: Item = Registry.register(
        BuiltInRegistries.ITEM,
        SOUL_KEY,
        Item(
            Item.Properties()
                .setId(SOUL_KEY)
                .rarity(Rarity.EPIC)
                .fireResistant()
                .stacksTo(1)
        )
    )


    val SMELTING_PICKAXE_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("smelting_pickaxe"))
    val SMELTING_PICKAXE: Item = Registry.register(
        BuiltInRegistries.ITEM,
        SMELTING_PICKAXE_KEY,
        SmeltingPickaxeItem(
            Item.Properties()
                .setId(SMELTING_PICKAXE_KEY)
                .pickaxe(ToolMaterial.NETHERITE, 1.0f, -2.8f)
                .enchantable(15)
                .rarity(Rarity.EPIC)
                .fireResistant()
        )
    )

    val DRILL_3X3_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("drill_upgrade_3x3"))
    val DRILL_3X3: Item = Registry.register(
        BuiltInRegistries.ITEM,
        DRILL_3X3_KEY,
        DrillUpgradeItem(radius = 1, Item.Properties().setId(DRILL_3X3_KEY).rarity(Rarity.UNCOMMON).stacksTo(1))
    )

    val DRILL_5X5_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("drill_upgrade_5x5"))
    val DRILL_5X5: Item = Registry.register(
        BuiltInRegistries.ITEM,
        DRILL_5X5_KEY,
        DrillUpgradeItem(radius = 2, Item.Properties().setId(DRILL_5X5_KEY).rarity(Rarity.RARE).stacksTo(1))
    )

    val DRILL_7X7_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("drill_upgrade_7x7"))
    val DRILL_7X7: Item = Registry.register(
        BuiltInRegistries.ITEM,
        DRILL_7X7_KEY,
        DrillUpgradeItem(radius = 3, Item.Properties().setId(DRILL_7X7_KEY).rarity(Rarity.EPIC).stacksTo(1))
    )

    val DRILL_9X9_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("drill_upgrade_9x9"))
    val DRILL_9X9: Item = Registry.register(
        BuiltInRegistries.ITEM,
        DRILL_9X9_KEY,
        DrillUpgradeItem(radius = 4, Item.Properties().setId(DRILL_9X9_KEY).rarity(Rarity.EPIC).fireResistant().stacksTo(1))
    )

    val SHADOW_BLADE_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("shadow_blade"))
    val SHADOW_BLADE: Item = Registry.register(
        BuiltInRegistries.ITEM,
        SHADOW_BLADE_KEY,
        ShadowBladeItem(
            Item.Properties()
                .setId(SHADOW_BLADE_KEY)
                .sword(ToolMaterial.NETHERITE, 5.0f, -2.2f)
                .enchantable(15)
                .rarity(Rarity.EPIC)
                .fireResistant()
        )
    )

    val DRAGON_KATANA_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("dragon_katana"))
    val DRAGON_KATANA: Item = Registry.register(
        BuiltInRegistries.ITEM,
        DRAGON_KATANA_KEY,
        DragonKatanaItem(
            Item.Properties()
                .setId(DRAGON_KATANA_KEY)
                .sword(ToolMaterial.NETHERITE, 5.0f, -2.4f)
                .enchantable(15)
                .rarity(Rarity.EPIC)
                .fireResistant()
        )
    )

    val THUNDER_AXE_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("thunder_axe"))
    val THUNDER_AXE: Item = Registry.register(
        BuiltInRegistries.ITEM,
        THUNDER_AXE_KEY,
        ThunderAxeItem(
            Item.Properties()
                .setId(THUNDER_AXE_KEY)
                .axe(ToolMaterial.NETHERITE, 7.0f, -2.8f)
                .attributes(
                    ItemAttributeModifiers.builder()
                        .add(
                            Attributes.MAX_HEALTH,
                            AttributeModifier(
                                Legendaruitem.id("thunder_axe_health"),
                                20.0,
                                AttributeModifier.Operation.ADD_VALUE
                            ),
                            EquipmentSlotGroup.HAND
                        )
                        .build()
                )
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .enchantable(15)
                .rarity(Rarity.EPIC)
                .fireResistant()
        )
    )

    val SCULK_CROSSBOW_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("sculk_crossbow"))
    val SCULK_CROSSBOW: Item = Registry.register(
        BuiltInRegistries.ITEM,
        SCULK_CROSSBOW_KEY,
        SculkCrossbowItem(
            Item.Properties()
                .setId(SCULK_CROSSBOW_KEY)
                .durability(650)
                .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                .enchantable(15)
                .rarity(Rarity.EPIC)
                .fireResistant()
        )
    )


    val GASTER_BLASTER_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, Legendaruitem.id("gaster_blaster"))
    val GASTER_BLASTER: Item = Registry.register(
        BuiltInRegistries.ITEM,
        GASTER_BLASTER_KEY,
        GasterBlasterItem(
            Item.Properties()
                .setId(GASTER_BLASTER_KEY)
                .durability(500)
                .enchantable(15)
                .rarity(Rarity.EPIC)
                .fireResistant()
        )
    )

    fun register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register { entries ->
            entries.accept(HEART)
            entries.accept(ARTIFICIAL_HEART)
            entries.accept(SOUL)
        }

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register { entries ->
            entries.accept(SMELTING_PICKAXE)
            entries.accept(DRILL_3X3)
            entries.accept(DRILL_5X5)
            entries.accept(DRILL_7X7)
            entries.accept(DRILL_9X9)
        }
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register { entries ->
            entries.accept(SHADOW_BLADE)
            entries.accept(DRAGON_KATANA)
            entries.accept(SCULK_CROSSBOW)
            entries.accept(GASTER_BLASTER)
        }
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.OP_BLOCKS).register { entries ->
            entries.accept(THUNDER_AXE)
        }
    }
}
