package legendaru.item.entity

import legendaru.item.config.ModConfig
import legendaru.item.item.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.Vec3

class SonicArrowEntity : AbstractArrow {

    constructor(type: EntityType<out SonicArrowEntity>, level: Level) : super(type, level) {
        this.isNoGravity = true
    }

    constructor(level: Level, shooter: LivingEntity) : super(
        ModEntities.SONIC_ARROW, shooter, level, ItemStack(ModItems.SCULK_CROSSBOW), null
    ) {
        this.isNoGravity = true
    }

    override fun tick() {
        val level = level()
        if (!level.isClientSide && level is ServerLevel) {
            level.sendParticles(ParticleTypes.SONIC_BOOM, this.x, this.y, this.z, 1, 0.0, 0.0, 0.0, 0.0)
            level.sendParticles(ParticleTypes.SCULK_SOUL, this.x, this.y, this.z, 2, 0.1, 0.1, 0.1, 0.01)
        }

        if (this.tickCount > 30) {
            if (!level.isClientSide && level is ServerLevel) {
                detonateSculk(level, this.position())
            }
            discard()
            return
        }

        super.tick()
    }

    override fun onHitEntity(result: EntityHitResult) {
        val target = result.entity
        val ownerEntity: Entity? = super.getOwner()
        if (target == ownerEntity) return

        val level = level()
        if (!level.isClientSide && level is ServerLevel) {
            val fixedDamage = ModConfig.data.sculkCrossbowDamage.toFloat().coerceAtLeast(1f)
            val source = level.damageSources().sonicBoom(ownerEntity ?: this)
            target.hurtServer(level, source, fixedDamage)

            detonateSculk(level, target.position())
            discard()
        }
    }

    override fun onHitBlock(result: BlockHitResult) {
        val level = level()
        if (!level.isClientSide && level is ServerLevel) {
            detonateSculk(level, result.location)
            discard()
        }
    }

    private fun detonateSculk(level: ServerLevel, center: Vec3) {
        val ownerEntity: Entity? = super.getOwner()
        val fixedDamage = ModConfig.data.sculkCrossbowDamage.toFloat().coerceAtLeast(1f)
        val radius = ModConfig.data.sculkCrossbowSculkRadius.coerceIn(1, 8)

        level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y + 0.5, center.z, 3, 0.4, 0.4, 0.4, 0.0)
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.5, center.z, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, center.x, center.y + 0.5, center.z, 30, 1.2, 0.8, 1.2, 0.05)
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5f, 1.0f)

        val blastBox = this.boundingBox.move(center.subtract(this.position())).inflate(radius.toDouble())
        val nearby = level.getEntitiesOfClass(LivingEntity::class.java, blastBox) {
            it != ownerEntity && it.isAlive
        }
        for (entity in nearby) {
            val source = level.damageSources().sonicBoom(ownerEntity ?: this)
            entity.hurtServer(level, source, fixedDamage)
            val knockback = entity.position().subtract(center).normalize().scale(1.1).add(0.0, 0.35, 0.0)
            entity.deltaMovement = entity.deltaMovement.add(knockback)
            entity.hurtMarked = true
        }

        val originPos = BlockPos.containing(center)
        for (dx in -radius..radius) {
            for (dy in -2..2) {
                for (dz in -radius..radius) {
                    val distSq = dx * dx + dz * dz
                    if (distSq > radius * radius) continue

                    val pos = originPos.offset(dx, dy, dz)
                    val state = level.getBlockState(pos)
                    val aboveState = level.getBlockState(pos.above())

                    if (!state.isAir &&
                        state.getDestroySpeed(level, pos) >= 0f &&
                        !state.`is`(Blocks.SCULK) &&
                        !state.`is`(Blocks.SCULK_SENSOR) &&
                        !state.`is`(Blocks.SCULK_SHRIEKER) &&
                        aboveState.isAir
                    ) {
                        level.setBlock(pos, Blocks.SCULK.defaultBlockState(), 3)
                        if (level.random.nextFloat() < 0.08f) {
                            level.setBlock(pos.above(), Blocks.SCULK_VEIN.defaultBlockState(), 3)
                        }
                    }
                }
            }
        }
    }

    override fun tryPickup(player: Player): Boolean = false

    override fun getDefaultPickupItem(): ItemStack = ItemStack(ModItems.SCULK_CROSSBOW)
}
