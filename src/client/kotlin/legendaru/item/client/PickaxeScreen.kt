package legendaru.item.client

import legendaru.item.screen.PickaxeScreenHandler
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory

class PickaxeScreen(
    handler: PickaxeScreenHandler,
    inventory: Inventory,
    title: Component
) : AbstractContainerScreen<PickaxeScreenHandler>(handler, inventory, title) {

    private val texture = ResourceLocation.withDefaultNamespace("textures/gui/container/hopper.png")

    init {
        imageHeight = 133
        inventoryLabelY = imageHeight - 94
    }

    override fun renderBg(guiGraphics: GuiGraphics, partialTick: Float, mouseX: Int, mouseY: Int) {
        val x = (width - imageWidth) / 2
        val y = (height - imageHeight) / 2
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256)
    }

    override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.render(guiGraphics, mouseX, mouseY, partialTick)
        renderTooltip(guiGraphics, mouseX, mouseY)
    }
}
