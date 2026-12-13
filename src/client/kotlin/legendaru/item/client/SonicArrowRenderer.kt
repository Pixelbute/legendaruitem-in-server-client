package legendaru.item.client

import com.mojang.blaze3d.vertex.PoseStack
import legendaru.item.entity.SonicArrowEntity
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.state.CameraRenderState

class SonicArrowRenderer(context: EntityRendererProvider.Context) :
    EntityRenderer<SonicArrowEntity, EntityRenderState>(context) {

    override fun createRenderState(): EntityRenderState = EntityRenderState()

    override fun submit(
        state: EntityRenderState,
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        cameraState: CameraRenderState
    ) {
    }
}
