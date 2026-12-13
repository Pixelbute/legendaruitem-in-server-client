package legendaru.item.entity

import legendaru.item.config.ModConfig
import legendaru.item.item.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.Vec3
import java.util.UUID

class ThunderAxeEntity : AbstractArrow {

    companion object {
        private val DATA_RETURNING: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(ThunderAxeEntity::class.java, EntityDataSerializers.BOOLEAN)
        private val DATA_PLANTED: EntityDataAccessor<Boolean> =
            SynchedEntityData.defineId(ThunderAxeEntity::class.java, EntityDataSerializers.BOOLEAN)

        private val ACTIVE_AXES = mutableMapOf<UUID, MutableList<ThunderAxeEntity>>()
    }

    private var axeStack: ItemStack = ItemStack(ModItems.THUNDER_AXE)
    private var clientSideReturnSoundPlayed = false
    private val hitEntitiesOnReturn = mutableSetOf<Int>()
    var ownerUuid: UUID? = null
        private set

    val isPlanted: Boolean
        get() = this.entityData.get(DATA_PLANTED)

    val isReturning: Boolean
        get() = this.entityData.get(DATA_RETURNING)

    constructor(type: EntityType<out ThunderAxeEntity>, level: Level) : super(type, level)

    constructor(level: Level, shooter: LivingEntity, stack: ItemStack) : super(
        ModEntities.THUNDER_AXE, shooter, level, stack.copy(), null
    ) {
        this.axeStack = stack.copy()
        this.ownerUuid = shooter.uuid
        ACTIVE_AXES.computeIfAbsent(shooter.uuid) { mutableListOf() }.add(this)
    }

    private fun resolveOwner(): Entity? {
        return super.getOwner() ?: ownerUuid?.let { level().getPlayerByUUID(it) }
    }

    private fun stickIntoBlock() {
        this.entityData.set(DATA_PLANTED, true)
        this.entityData.set(DATA_RETURNING, false)
        this.isInGround = true
        this.deltaMovement = Vec3.ZERO
    }

    fun startReturnTo(player: ServerPlayer) {
        this.setOwner(player)
        this.ownerUuid = player.uuid
        this.entityData.set(DATA_PLANTED, false)
        this.entityData.set(DATA_RETURNING, true)
        this.isInGround = false
        this.noPhysics = true
        this.clientSideReturnSoundPlayed = false
        this.hitEntitiesOnReturn.clear()

        val level = player.level() as ServerLevel
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.x, this.y + 0.5, this.z, 30, 0.4, 0.5, 0.4, 0.12)
        level.playSound(null, this.x, this.y, this.z, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.2f, 0.9f)

        if (this.level() != player.level() || this.distanceTo(player) > 96.0f) {
            giveBackToPlayer(player)
        }
    }

    private fun giveBackToPlayer(player: Player) {
        if (!player.inventory.add(axeStack)) {
            player.drop(axeStack, false)
        }
        player.level().playSound(null, player.x, player.y, player.z, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.2f)
        discard()
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(DATA_RETURNING, false)
        builder.define(DATA_PLANTED, false)
    }

    override fun tick() {
        if (isPlanted && !isReturning) {
            this.deltaMovement = Vec3.ZERO
            if (level().isClientSide && this.tickCount % 10 == 0) {
                level().addParticle(
                    ParticleTypes.ELECTRIC_SPARK,
                    this.x + (random.nextDouble() - 0.5) * 0.4,
                    this.y + 0.6,
                    this.z + (random.nextDouble() - 0.5) * 0.4,
                    0.0, 0.05, 0.0
                )
            }
            return
        }

        if (isReturning) {
            val ownerEntity = resolveOwner()
            if (ownerEntity == null || !ownerEntity.isAlive) {
                if (!level().isClientSide) {
                    spawnAtLocation(level() as ServerLevel, axeStack)
                    discard()
                }
                return
            }

            this.noPhysics = true
            val toOwner = ownerEntity.eyePosition.subtract(this.position())
            val dist = toOwner.length()

            if (dist < 1.8) {
                if (!level().isClientSide && ownerEntity is Player) {
                    giveBackToPlayer(ownerEntity)
                }
                return
            }

            val speed = 1.35
            val velocity = toOwner.normalize().scale(speed)
            this.deltaMovement = velocity
            this.setPos(this.x + velocity.x, this.y + velocity.y, this.z + velocity.z)

            if (!clientSideReturnSoundPlayed) {
                playSound(SoundEvents.TRIDENT_RETURN, 1.0f, 1.0f)
                clientSideReturnSoundPlayed = true
            }

            if (!level().isClientSide && level() is ServerLevel) {
                val serverLevel = level() as ServerLevel

                val minPos = BlockPos.containing(this.boundingBox.inflate(0.35).minPosition)
                val maxPos = BlockPos.containing(this.boundingBox.inflate(0.35).maxPosition)
                for (bx in minPos.x..maxPos.x) {
                    for (by in minPos.y..maxPos.y) {
                        for (bz in minPos.z..maxPos.z) {
                            val bPos = BlockPos(bx, by, bz)
                            val bState = serverLevel.getBlockState(bPos)
                            if (!bState.isAir && bState.getDestroySpeed(serverLevel, bPos) >= 0f) {
                                serverLevel.destroyBlock(bPos, true, ownerEntity)
                            }
                        }
                    }
                }

                val returnDamage = ModConfig.data.thunderAxeThrowDamage.toFloat().coerceAtLeast(1f)
                val targets = serverLevel.getEntitiesOfClass(LivingEntity::class.java, this.boundingBox.inflate(0.6)) {
                    it != ownerEntity && it.isAlive && !hitEntitiesOnReturn.contains(it.id)
                }
                for (target in targets) {
                    hitEntitiesOnReturn.add(target.id)
                    val source = this.damageSources().trident(this, ownerEntity)
                    target.hurtServer(serverLevel, source, returnDamage)
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.x, target.y + 1.0, target.z, 20, 0.3, 0.5, 0.3, 0.1)
                }

                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.x, this.y, this.z, 4, 0.1, 0.1, 0.1, 0.02)
            }
            return
        }

        if (level().isClientSide) {
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.x, this.y, this.z, 0.0, 0.0, 0.0)
        }

        super.tick()
    }

    override fun onHitEntity(result: EntityHitResult) {
        if (isReturning || isPlanted) return
        val target = result.entity
        val ownerEntity = resolveOwner()
        if (target == ownerEntity) return

        val level = level()
        if (!level.isClientSide && level is ServerLevel) {
            val throwDamage = ModConfig.data.thunderAxeThrowDamage.toFloat().coerceAtLeast(1f)
            val source = this.damageSources().trident(this, ownerEntity ?: this)
            target.hurtServer(level, source, throwDamage)

            strikeLightning(level, target.position())
        }
    }

    override fun onHitBlock(result: BlockHitResult) {
        super.onHitBlock(result)
        if (isReturning || isPlanted) return

        stickIntoBlock()
        val level = level()
        if (!level.isClientSide && level is ServerLevel) {
            strikeLightning(level, result.location)
            (resolveOwner() as? ServerPlayer)?.displayClientMessage(
                Component.literal("§eГром-секира воткнулась! Нажмите F8 для возврата."),
                true
            )
        }
    }

    private fun strikeLightning(level: ServerLevel, pos: Vec3) {
        val bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED) ?: return
        bolt.snapTo(pos.x, pos.y, pos.z)
        val shooter = resolveOwner()
        if (shooter is ServerPlayer) {
            bolt.cause = shooter
        }
        level.addFreshEntity(bolt)

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 1.0, pos.z, 35, 0.5, 0.8, 0.5, 0.12)
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.WEATHER, 1.0f, 1.0f)
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        super.addAdditionalSaveData(output)
        output.putBoolean("Planted", isPlanted)
        ownerUuid?.let { output.putString("OwnerUUID", it.toString()) }
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        super.readAdditionalSaveData(input)
        val planted = input.getBooleanOr("Planted", false)
        if (planted) stickIntoBlock()
        val uuidStr = input.getStringOr("OwnerUUID", "")
        if (uuidStr.isNotEmpty()) {
            val uuid = UUID.fromString(uuidStr)
            this.ownerUuid = uuid
            ACTIVE_AXES.computeIfAbsent(uuid) { mutableListOf() }.add(this)
        }
    }
    override fun remove(reason: RemovalReason) {
        ownerUuid?.let { uuid ->
            ACTIVE_AXES[uuid]?.remove(this)
        }
        super.remove(reason)
    }
    override fun tryPickup(player: Player): Boolean = false
    override fun getDefaultPickupItem(): ItemStack =
        (axeStack as ItemStack?)?.copy() ?: ItemStack(ModItems.THUNDER_AXE)
    object RecallManager {
        fun recallAllFor(player: ServerPlayer): Int {
            val list = ACTIVE_AXES[player.uuid]?.toList() ?: return 0
            var count = 0
            for (axe in list) {
                if (axe.isAlive && !axe.isReturning) {
                    axe.startReturnTo(player)
                    count++
                }
            }
            return count
        }
    }
}