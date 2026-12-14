package legendaru.item.world

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderSet
import net.minecraft.core.registries.Registries
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.levelgen.structure.BuiltinStructures
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType
import kotlin.math.abs

class SoulLimitSavedData(
    var soulSpawned: Boolean = false,
    var targetCityFound: Boolean = false,
    var targetX: Int = 0,
    var targetZ: Int = 0
) : SavedData() {

    companion object {
        private val CODEC: Codec<SoulLimitSavedData> = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.BOOL.fieldOf("soulSpawned").forGetter { it.soulSpawned },
                Codec.BOOL.fieldOf("targetCityFound").forGetter { it.targetCityFound },
                Codec.INT.fieldOf("targetX").forGetter { it.targetX },
                Codec.INT.fieldOf("targetZ").forGetter { it.targetZ }
            ).apply(instance, ::SoulLimitSavedData)
        }

        private val TYPE = SavedDataType(
            "legendaruitem_soul_limit",
            { SoulLimitSavedData() },
            CODEC,
            null
        )

        fun get(server: MinecraftServer): SoulLimitSavedData {
            val data = server.overworld().dataStorage.computeIfAbsent(TYPE)
            if (!data.targetCityFound && !data.soulSpawned) {
                val overworld = server.overworld()
                val spawnPos = overworld.respawnData.pos()
                val registry = server.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                val ancientCityHolder = registry.get(BuiltinStructures.ANCIENT_CITY).orElse(null)

                if (ancientCityHolder != null) {
                    val nearest = overworld.chunkSource.generator.findNearestMapStructure(
                        overworld,
                        HolderSet.direct(ancientCityHolder),
                        spawnPos,
                        150,
                        false
                    )
                    if (nearest != null) {
                        data.targetCityFound = true
                        data.targetX = nearest.first.x
                        data.targetZ = nearest.first.z
                        data.setDirty()
                    }
                }
            }
            return data
        }

        fun tryClaimUniqueSoulAt(server: MinecraftServer, chestPos: BlockPos): Boolean {
            val data = get(server)
            if (data.soulSpawned) {
                return false
            }

            if (data.targetCityFound) {
                val dx = abs(chestPos.x - data.targetX)
                val dz = abs(chestPos.z - data.targetZ)
                if (dx !in 0..160 || dz !in 0..160) {
                    return false
                }
            }

            data.soulSpawned = true
            data.setDirty()
            return true
        }
    }
}
