package legendaru.item.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import legendaru.item.Legendaruitem
import legendaru.item.entity.GasterBlasterEntity
import legendaru.item.item.ModItems
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.item.ItemModelResolver
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.state.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.core.component.DataComponents
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import kotlin.math.sin

class GasterBlasterRenderer(context: EntityRendererProvider.Context) :
    EntityRenderer<GasterBlasterEntity, GasterBlasterRenderer.BlasterRenderState>(context) {

    private val itemModelResolver: ItemModelResolver = context.itemModelResolver

    // Вспомогательный стек, ссылающийся на модель items/gaster_blaster_jaw.json
    private val jawModelStack: ItemStack by lazy {
        ItemStack(Items.PAPER).apply {
            set(DataComponents.ITEM_MODEL, Legendaruitem.id("gaster_blaster_jaw"))
        }
    }

    class BlasterRenderState : EntityRenderState() {
        val headState = ItemStackRenderState()
        val jawState = ItemStackRenderState()
        var yRot: Float = 0f
        var xRot: Float = 0f
        var isFiring: Boolean = false
        var age: Float = 0f
    }

    override fun createRenderState(): BlasterRenderState = BlasterRenderState()

    override fun extractRenderState(
        entity: GasterBlasterEntity,
        state: BlasterRenderState,
        partialTick: Float
    ) {
        super.extractRenderState(entity, state, partialTick)
        state.yRot = Mth.lerp(partialTick, entity.yRotO, entity.yRot)
        state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.xRot)
        state.isFiring = entity.isFiring
        state.age = entity.tickCount + partialTick

        itemModelResolver.updateForTopItem(
            state.headState,
            ItemStack(ModItems.GASTER_BLASTER),
            ItemDisplayContext.FIXED,
            entity.level(),
            null,
            entity.id
        )

        itemModelResolver.updateForTopItem(
            state.jawState,
            jawModelStack,
            ItemDisplayContext.FIXED,
            entity.level(),
            null,
            entity.id + 10000
        )
    }

    override fun submit(
        state: BlasterRenderState,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        cameraState: CameraRenderState
    ) {
        poseStack.pushPose()
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - state.yRot))
        poseStack.mulPose(Axis.XP.rotationDegrees(-state.xRot))

        val scale = if (state.isFiring) 2.2f else 1.8f
        poseStack.scale(scale, scale, scale)

        // Вычисляем раскрытие челюсти: во время зарядки плавно открывается до 35°, при выстреле вибрирует
        val chargeProgress = (state.age / GasterBlasterEntity.CHARGE_TICKS.toFloat()).coerceIn(0f, 1f)
        val jawOpenAngle = if (state.isFiring) {
            35.0f + sin(state.age * 2.5f) * 4.0f
        } else {
            chargeProgress * 35.0f
        }

        // 1. Рендер верхней (основной) части черепа
        poseStack.pushPose()
        if (state.isFiring) {
            poseStack.mulPose(Axis.XP.rotationDegrees(-8.0f))
        }
        state.headState.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0)
        poseStack.popPose()

        // 2. Рендер нижней челюсти с поворотом вниз
        poseStack.pushPose()
        poseStack.translate(0.0, -0.05 * (jawOpenAngle / 35.0), -0.05 * (jawOpenAngle / 35.0))
        poseStack.mulPose(Axis.XP.rotationDegrees(jawOpenAngle))
        state.jawState.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0)
        poseStack.popPose()

        poseStack.popPose()
        super.submit(state, poseStack, collector, cameraState)
    }
}
