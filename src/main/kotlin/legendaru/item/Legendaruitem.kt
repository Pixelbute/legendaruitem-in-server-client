package legendaru.item

import legendaru.item.config.ModConfig
import legendaru.item.event.ModEvents
import legendaru.item.item.ModItems
import legendaru.item.network.HeartAnimationPayload
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.resources.ResourceLocation
import org.slf4j.LoggerFactory

object Legendaruitem : ModInitializer {
	const val MOD_ID: String = "legendaruitem"
	private val LOGGER = LoggerFactory.getLogger(MOD_ID)

	override fun onInitialize() {
		ModConfig.load()

		PayloadTypeRegistry.playS2C().register(
			HeartAnimationPayload.TYPE,
			HeartAnimationPayload.STREAM_CODEC
		)

		ModItems.register()
		ModEvents.register()

		LOGGER.info("Legendaruitem initialized!")
	}

	fun id(path: String): ResourceLocation =
		ResourceLocation.fromNamespaceAndPath(MOD_ID, path)
}
