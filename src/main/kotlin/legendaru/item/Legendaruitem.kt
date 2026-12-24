package legendaru.item

import legendaru.item.config.ModConfig
import legendaru.item.entity.ModEntities
import legendaru.item.entity.ThunderAxeEntity
import legendaru.item.event.ModEvents
import legendaru.item.event.QuantumEvents
import legendaru.item.item.ModItems
import legendaru.item.item.ShadowBladeItem
import legendaru.item.network.HeartAnimationPayload
import legendaru.item.network.RecallThunderAxePayload
import legendaru.item.network.ShadowBladeUsePayload
import legendaru.item.network.ShadowStealthSyncPayload
import legendaru.item.screen.ModScreenHandlers
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.InteractionHand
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

		PayloadTypeRegistry.playS2C().register(
			ShadowStealthSyncPayload.TYPE,
			ShadowStealthSyncPayload.STREAM_CODEC
		)

		PayloadTypeRegistry.playC2S().register(
			ShadowBladeUsePayload.TYPE,
			ShadowBladeUsePayload.STREAM_CODEC
		)

		PayloadTypeRegistry.playC2S().register(
			RecallThunderAxePayload.TYPE,
			RecallThunderAxePayload.STREAM_CODEC
		)

		ServerPlayNetworking.registerGlobalReceiver(ShadowBladeUsePayload.TYPE) { _, context ->
			val player = context.player()
			context.server().execute {
				val mainHand = player.mainHandItem
				val offHand = player.offhandItem

				when {
					mainHand.item is ShadowBladeItem ->
						ShadowBladeItem.activate(player, mainHand, InteractionHand.MAIN_HAND)
					offHand.item is ShadowBladeItem ->
						ShadowBladeItem.activate(player, offHand, InteractionHand.OFF_HAND)
				}
			}
		}

		ServerPlayNetworking.registerGlobalReceiver(RecallThunderAxePayload.TYPE) { _, context ->
			val player = context.player()
			context.server().execute {
				val recalled = ThunderAxeEntity.RecallManager.recallAllFor(player)
				if (recalled > 0) {
					player.displayClientMessage(Component.literal("§eГром-секира летит обратно к вам!"), true)
				}
			}
		}

		ModEntities.register()
		ModScreenHandlers.register()
		ModItems.register()
		ModEvents.register()
		QuantumEvents.register()


		LOGGER.info("Legendaruitem initialized!")
	}

	fun id(path: String): ResourceLocation =
		ResourceLocation.fromNamespaceAndPath(MOD_ID, path)
}
