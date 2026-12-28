package tech.jarno.wandofvariance.client.gui.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import tech.jarno.wandofvariance.menu.WandOfVarianceMenu;

import static tech.jarno.wandofvariance.WandOfVariance.id;

public class WandOfVarianceScreen extends AbstractContainerScreen<WandOfVarianceMenu> {

    private static final Identifier TEXTURE = id("textures/gui/wandofvariance.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 142;

    public WandOfVarianceScreen(WandOfVarianceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, WIDTH, HEIGHT);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
    }
}
