package tech.jarno.wandofvariance.client.gui.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import tech.jarno.wandofvariance.menu.WandOfVarianceMenu;

import static tech.jarno.wandofvariance.WandOfVariance.id;

public class WandOfVarianceScreen extends AbstractContainerScreen<WandOfVarianceMenu> {

    private static final ResourceLocation TEXTURE = id("textures/gui/wandofvariance.png");

    public WandOfVarianceScreen(WandOfVarianceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = 142;
        inventoryLabelY = 48;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
