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
        var shadowBladeInvisibilitySeconds: Int = 60,
        var shadowBladeSpeedSeconds: Int = 50,
        var shadowBladeSpeedLevel: Int = 2,
        var shadowBladeJumpBoostSeconds: Int = 50,
        var shadowBladeJumpBoostLevel: Int = 2,
        var shadowBladeCooldownSeconds: Int = 75,
        var shadowBladeDurabilityCost: Int = 5,
        var dragonKatanaTeleportRadius: Double = 10.0,
        var dragonKatanaCooldownSeconds: Int = 30,
        var dragonKatanaDurabilityCost: Int = 2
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
