package legendaru.item.client

import com.mojang.blaze3d.platform.InputConstants
import legendaru.item.Legendaruitem
import legendaru.item.config.ModConfig
import legendaru.item.entity.ModEntities
import legendaru.item.item.GasterBlasterItem
import legendaru.item.item.ShadowBladeItem
import legendaru.item.network.HeartAnimationPayload
import legendaru.item.network.RecallThunderAxePayload
import legendaru.item.network.ShadowBladeUsePayload
import legendaru.item.network.ShadowStealthSyncPayload
import legendaru.item.screen.ModScreenHandlers
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.KeyMapping
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraft.client.renderer.entity.EntityRenderers
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.LivingEntity
import org.lwjgl.glfw.GLFW

object LegendaruitemClient : ClientModInitializer {

	private val CATEGORY = KeyMapping.Category.register(Legendaruitem.id("category"))
	private lateinit var shadowBladeKey: KeyMapping
	private lateinit var recallAxeKey: KeyMapping

	private val shadowStealthEntities = mutableMapOf<Int, Int>()

	@JvmStatic
	fun isFullShadowInvisible(
		entity: LivingEntity
	): Boolean {
		return entity.hasEffect(MobEffects.INVISIBILITY) && shadowStealthEntities.containsKey(entity.id)
	}

	@JvmStatic
	fun activateClientStealth(entityId: Int, durationTicks: Int) {
		shadowStealthEntities[entityId] = durationTicks
	}

	override fun onInitializeClient() {
		MenuScreens.register(ModScreenHandlers.PICKAXE_MENU, ::PickaxeScreen)
		EntityRenderers.register(ModEntities.THUNDER_AXE, ::ThunderAxeRenderer)
		EntityRenderers.register(ModEntities.SONIC_ARROW, ::SonicArrowRenderer)
		EntityRenderers.register(ModEntities.GASTER_BLASTER, ::GasterBlasterRenderer)

		shadowBladeKey = KeyBindingHelper.registerKeyBinding(
			KeyMapping(
				"key.legendaruitem.shadow_blade",
				InputConstants.Type.MOUSE,
				GLFW.GLFW_MOUSE_BUTTON_RIGHT,
				CATEGORY
			)
		)

		recallAxeKey = KeyBindingHelper.registerKeyBinding(
			KeyMapping(
				"key.legendaruitem.recall_thunder_axe",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_F8,
				CATEGORY
			)
		)

		ClientTickEvents.END_CLIENT_TICK.register { client ->
			val iterator = shadowStealthEntities.iterator()
			while (iterator.hasNext()) {
				val entry = iterator.next()
				val left = entry.value - 1
				if (left in Int.MIN_VALUE..0) iterator.remove() else entry.setValue(left)
			}

			// Блокировка движения и визуального поворота тела/головы, пока в руке Гастер-Бластер (без зума камеры)
			val p = client.player
			if (p != null && (p.mainHandItem.item is GasterBlasterItem || p.offhandItem.item is GasterBlasterItem)) {
				p.zza = 0.0f
				p.xxa = 0.0f
				p.setJumping(false)
				p.setDeltaMovement(0.0, p.deltaMovement.y.coerceAtMost(0.0), 0.0)
				p.yBodyRot = p.yBodyRotO
				p.yHeadRot = p.yHeadRotO
			}


			while (shadowBladeKey.consumeClick()) {
				val player = client.player ?: continue
				if (player.mainHandItem.item is ShadowBladeItem || player.offhandItem.item is ShadowBladeItem) {
					ClientPlayNetworking.send(ShadowBladeUsePayload.INSTANCE)
					if (!player.cooldowns.isOnCooldown(player.mainHandItem) && !player.cooldowns.isOnCooldown(player.offhandItem)) {
						activateClientStealth(player.id, ModConfig.data.shadowBladeInvisibilitySeconds * 20)
					}
				}
			}

			while (recallAxeKey.consumeClick()) {
				if (client.player != null) {
					ClientPlayNetworking.send(RecallThunderAxePayload.INSTANCE)
				}
			}
		}

		ClientPlayNetworking.registerGlobalReceiver(ShadowStealthSyncPayload.TYPE) { payload, context ->
			context.client().execute {
				activateClientStealth(payload.entityId, payload.durationTicks)
			}
		}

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
