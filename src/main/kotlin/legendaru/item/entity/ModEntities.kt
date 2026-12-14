package legendaru.item.entity

import legendaru.item.Legendaruitem
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory

object ModEntities {
    val THUNDER_AXE_KEY: ResourceKey<EntityType<*>> =
        ResourceKey.create(Registries.ENTITY_TYPE, Legendaruitem.id("thunder_axe"))

    val THUNDER_AXE: EntityType<ThunderAxeEntity> = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        THUNDER_AXE_KEY,
        EntityType.Builder.of(::ThunderAxeEntity, MobCategory.MISC)
            .sized(0.6f, 0.6f)
            .clientTrackingRange(8)
            .updateInterval(5)
            .build(THUNDER_AXE_KEY)
    )

    val SONIC_ARROW_KEY: ResourceKey<EntityType<*>> =
        ResourceKey.create(Registries.ENTITY_TYPE, Legendaruitem.id("sonic_arrow"))

    val SONIC_ARROW: EntityType<SonicArrowEntity> = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        SONIC_ARROW_KEY,
        EntityType.Builder.of(::SonicArrowEntity, MobCategory.MISC)
            .sized(0.5f, 0.5f)
            .clientTrackingRange(8)
            .updateInterval(2)
            .build(SONIC_ARROW_KEY)
    )

    val GASTER_BLASTER_KEY: ResourceKey<EntityType<*>> =
        ResourceKey.create(Registries.ENTITY_TYPE, Legendaruitem.id("gaster_blaster"))

    val GASTER_BLASTER: EntityType<GasterBlasterEntity> = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        GASTER_BLASTER_KEY,
        EntityType.Builder.of(::GasterBlasterEntity, MobCategory.MISC)
            .sized(1.2f, 1.2f)
            .clientTrackingRange(8)
            .updateInterval(1)
            .build(GASTER_BLASTER_KEY)
    )

    fun register() {}
}
