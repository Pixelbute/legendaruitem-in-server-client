package legendaru.item.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import legendaru.item.entity.ThunderAxeEntity
import legendaru.item.item.ModItems
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.item.ItemModelResolver
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.state.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

class ThunderAxeRenderer(context: EntityRendererProvider.Context) :
    EntityRenderer<ThunderAxeEntity, ThunderAxeRenderer.ThunderAxeRenderState>(context) {

    private val itemModelResolver: ItemModelResolver = context.itemModelResolver

    class ThunderAxeRenderState : EntityRenderState() {
        val itemState = ItemStackRenderState()
        var yRot: Float = 0f
        var xRot: Float = 0f
        var spinAngle: Float = 0f
        var isPlanted: Boolean = false
    }

    override fun createRenderState(): ThunderAxeRenderState = ThunderAxeRenderState()

    override fun extractRenderState(
        entity: ThunderAxeEntity,
        state: ThunderAxeRenderState,
        partialTick: Float
    ) {
        super.extractRenderState(entity, state, partialTick)
        state.yRot = Mth.lerp(partialTick, entity.yRotO, entity.yRot)
        state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.xRot)
        state.isPlanted = entity.isPlanted
        state.spinAngle = if (entity.isPlanted) 0f else (entity.tickCount + partialTick) * 40f

        itemModelResolver.updateForTopItem(
            state.itemState,
            ItemStack(ModItems.THUNDER_AXE),
            ItemDisplayContext.FIXED,
            entity.level(),
            null,
            entity.id
        )
    }

    override fun submit(
        state: ThunderAxeRenderState,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        cameraState: CameraRenderState
    ) {
        poseStack.pushPose()
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0f))

        if (state.isPlanted) {
            poseStack.translate(0.0, 0.35, 0.0)
            poseStack.mulPose(Axis.ZP.rotationDegrees(-135.0f))
        } else {
            poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRot))
            poseStack.mulPose(Axis.ZP.rotationDegrees(-state.spinAngle))
        }

        poseStack.scale(1.5f, 1.5f, 1.5f)
        state.itemState.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0)
        poseStack.popPose()

        super.submit(state, poseStack, collector, cameraState)
    }
}
