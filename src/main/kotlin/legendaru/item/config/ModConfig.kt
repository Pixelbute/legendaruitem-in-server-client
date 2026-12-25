package legendaru.item.config

import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.io.File

object ModConfig {
    private val GSON = GsonBuilder().setPrettyPrinting().create()
    private val CONFIG_FILE: File = FabricLoader.getInstance().configDir.resolve("legendaruitem.json").toFile()

    data class ConfigData(
        var smeltsPerLavaBucket: Int = 1000,
        var maxLavaBuckets: Int = 2,

        var shadowBladeFullInvisibilitySeconds: Int = 20,
        var shadowBladeInvisibilitySeconds: Int = 40,
        var shadowBladeSpeedSeconds: Int = 30,
        var shadowBladeSpeedLevel: Int = 2,
        var shadowBladeCooldownSeconds: Int = 45,
        var shadowBladeDurabilityCost: Int = 5,

        var dragonKatanaTeleportDistance: Double = 5.0,
        var dragonKatanaMaxCharges: Int = 2,
        var dragonKatanaCooldownSeconds: Int = 30,
        var dragonKatanaDurabilityCost: Int = 2,

        var thunderAxeThrowDamage: Double = 14.0,
        var thunderAxeCooldownSeconds: Int = 5,
        var thunderAxeDurabilityCost: Int = 2,
        var thunderAxeStrikeOnHit: Boolean = true,

        var sculkCrossbowDamage: Double = 7.0,
        var sculkCrossbowCooldownSeconds: Int = 45,
        var sculkCrossbowSculkRadius: Int = 3,
        var sculkCrossbowDurabilityCost: Int = 2,

        var gasterBlasterDamage: Double = 19.0,
        var gasterBlasterRange: Double = 50.0,
        var gasterBlasterCooldownSeconds: Int = 20,
        var gasterBlasterDurabilityCost: Int = 2,

        var maxMacesInWorld: Int = 3,
        var maceCooldownSeconds: Int = 15,
        var maceCooldownOnlyOnSmash: Boolean = true
    )


    var data: ConfigData = ConfigData()
        private set

    fun load() {
        if (CONFIG_FILE.exists()) {
            try {
                data = GSON.fromJson(CONFIG_FILE.readText(), ConfigData::class.java) ?: ConfigData()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        save()
    }

    fun save() {
        CONFIG_FILE.parentFile?.mkdirs()
        CONFIG_FILE.writeText(GSON.toJson(data))
    }
}

