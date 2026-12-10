package legendaru.item.client

import legendaru.item.network.HeartAnimationPayload
import legendaru.item.screen.ModScreenHandlers
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraft.core.particles.ParticleTypes

object LegendaruitemClient : ClientModInitializer {
	override fun onInitializeClient() {
		// Регистрация экрана инвентаря кирки
		MenuScreens.register(ModScreenHandlers.PICKAXE_MENU, ::PickaxeScreen)

		// Регистрация анимации сердца
		ClientPlayNetworking.registerGlobalReceiver(HeartAnimationPayload.TYPE) { payload, context ->
			val client = context.client()
			client.execute {
				val player = client.player ?: return@execute
				client.gameRenderer.displayItemActivation(payload.stack)
				client.particleEngine.createTrackingEmitter(player, ParticleTypes.TOTEM_OF_UNDYING, 30)
			}
		}
	}
}
