package legendaru.item.entity

import legendaru.item.config.ModConfig
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.sqrt

class GasterBlasterEntity : Entity {

    companion object {
        private val DATA_FIRING: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(GasterBlasterEntity::class.java, EntityDataSerializers.BOOLEAN)

        const val CHARGE_TICKS = 22
        const val FIRE_TICKS = 20
        const val TOTAL_TICKS = CHARGE_TICKS + FIRE_TICKS
    }

    var ownerUuid: UUID? = null
        private set

    val isFiring: Boolean
        get() = this.entityData.get(DATA_FIRING)

    constructor(type: EntityType<out GasterBlasterEntity>, level: Level) : super(type, level) {
        this.noPhysics = true
    }

    constructor(level: Level, owner: ServerPlayer, spawnPos: Vec3) : super(ModEntities.GASTER_BLASTER, level) {
        this.noPhysics = true
        this.ownerUuid = owner.uuid
        this.setPos(spawnPos.x, spawnPos.y, spawnPos.z)
        aimAt(getPlayerLookTarget(level as ServerLevel, owner, 50.0))
    }

    private fun getPlayerLookTarget(level: ServerLevel, player: ServerPlayer, maxRange: Double): Vec3 {
        val start = player.eyePosition
        val end = start.add(player.lookAngle.scale(maxRange))
        val hit = level.clip(ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
        return if (hit.type == HitResult.Type.BLOCK) hit.location else end
    }

    private fun aimAt(targetPos: Vec3) {
        val diff = targetPos.subtract(this.position())
        val horizDist = sqrt(diff.x * diff.x + diff.z * diff.z)
        val targetYaw = (atan2(-diff.x, diff.z) * (180.0 / Math.PI)).toFloat()
        val targetPitch = (-atan2(diff.y, horizDist) * (180.0 / Math.PI)).toFloat()

        this.yRot = targetYaw
        this.xRot = targetPitch
        this.yRotO = targetYaw
        this.xRotO = targetPitch
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(DATA_FIRING, false)
    }

    override fun tick() {
        super.tick()

        val level = level()
        if (level.isClientSide) {
            if (isFiring) {
                level.addParticle(ParticleTypes.END_ROD, this.x, this.y, this.z, 0.0, 0.0, 0.0)
            }
            return
        }

        val serverLevel = level as ServerLevel
        val owner = ownerUuid?.let { serverLevel.server.playerList.getPlayer(it) }

        if (this.tickCount == 1) {
            serverLevel.playSound(null, this.x, this.y, this.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4f, 1.6f)
        }

        // Фаза 1: Зарядка — бластер нацеливается на точку взгляда игрока (включая блоки и мобов до 50 блоков)
        if (this.tickCount in 1..CHARGE_TICKS) {
            if (owner != null && owner.isAlive) {
                val range = ModConfig.data.gasterBlasterRange.coerceIn(10.0, 100.0)
                val targetPoint = getPlayerLookTarget(serverLevel, owner, range)
                aimAt(targetPoint)
            }

            serverLevel.sendParticles(ParticleTypes.END_ROD, this.x, this.y, this.z, 4, 0.35, 0.35, 0.35, 0.03)
            return
        }

        // Переход к выстрелу
        if (this.tickCount == CHARGE_TICKS + 1) {
            this.entityData.set(DATA_FIRING, true)
            serverLevel.playSound(null, this.x, this.y, this.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6f, 1.2f)
            serverLevel.playSound(null, this.x, this.y, this.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.4f)
        }

        // Фаза 2: Выстрел лучом на 50 блоков
        if (this.tickCount in (CHARGE_TICKS + 1)..TOTAL_TICKS) {
            fireBeam(serverLevel, owner)
        }

        if (this.tickCount > TOTAL_TICKS) {
            serverLevel.sendParticles(ParticleTypes.CLOUD, this.x, this.y, this.z, 15, 0.3, 0.3, 0.3, 0.04)
            discard()
        }
    }

    private fun fireBeam(level: ServerLevel, owner: ServerPlayer?) {
        val cfg = ModConfig.data
        val range = cfg.gasterBlasterRange.coerceIn(10.0, 100.0)
        // Общий урон 19 ХП разделён равномерно между 5 бластерами (и 5 тиками удара луча)
        val totalPerBlaster = cfg.gasterBlasterDamage / 5.0
        val damagePerHit = (totalPerBlaster / 5.0).toFloat().coerceAtLeast(0.2f)

        val dir = Vec3.directionFromRotation(this.xRot, this.yRot).normalize()
        val start = this.position().add(dir.scale(0.8))

        val maxEnd = start.add(dir.scale(range))
        val blockHit = level.clip(ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
        val actualEnd = if (blockHit.type == HitResult.Type.BLOCK) blockHit.location else maxEnd
        val actualDist = start.distanceTo(actualEnd)

        val stepCount = (actualDist * 2.0).toInt().coerceAtLeast(1)
        for (i in 0..stepCount) {
            val dist = (i.toDouble() / stepCount) * actualDist
            val point = start.add(dir.scale(dist))
            level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 2, 0.16, 0.16, 0.16, 0.01)
            if (i % 8 == 0) {
                level.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0)
            }
        }

        if (this.tickCount % 4 == 0) {
            val searchBox = AABB(start, actualEnd).inflate(1.2)
            val targets = level.getEntitiesOfClass(LivingEntity::class.java, searchBox) { entity ->
                entity != owner && entity.isAlive && isPointNearBeam(entity.boundingBox.center, start, dir, actualDist, 1.35)
            }

            val source = level.damageSources().sonicBoom(owner ?: this)
            for (target in targets) {
                target.hurtServer(level, source, damagePerHit)
                target.addEffect(MobEffectInstance(MobEffects.WITHER, 80, 1, false, true, true))
                val knockback = dir.scale(0.55).add(0.0, 0.15, 0.0)
                target.deltaMovement = target.deltaMovement.add(knockback)
                target.hurtMarked = true
            }
        }
    }

    private fun isPointNearBeam(point: Vec3, origin: Vec3, dir: Vec3, maxDist: Double, radius: Double): Boolean {
        val toPoint = point.subtract(origin)
        val proj = toPoint.dot(dir)
        if (proj !in 0.0..maxDist) return false
        val closest = origin.add(dir.scale(proj))
        return point.distanceToSqr(closest) <= radius * radius
    }

    override fun hurtServer(level: ServerLevel, source: DamageSource, amount: Float): Boolean = false

    override fun readAdditionalSaveData(input: ValueInput) {
        val uuidStr = input.getStringOr("OwnerUUID", "")
        if (uuidStr.isNotEmpty()) {
            ownerUuid = runCatching { UUID.fromString(uuidStr) }.getOrNull()
        }
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        ownerUuid?.let { output.putString("OwnerUUID", it.toString()) }
    }
}
