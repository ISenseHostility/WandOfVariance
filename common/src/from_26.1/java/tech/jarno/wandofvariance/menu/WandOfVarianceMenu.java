package tech.jarno.wandofvariance.menu;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;

public class WandOfVarianceMenu extends WandMenu {

    public WandOfVarianceMenu(MenuType<?> menuType, int containerId, Inventory playerInventory) {
        super(menuType, containerId, playerInventory);
    }

    public WandOfVarianceMenu(MenuType<?> menuType, int containerId, Inventory playerInventory, InteractionHand hand) {
        super(menuType, containerId, playerInventory, hand);
    }

    @Override
    protected void addPlayerSlots(Inventory playerInventory, int x, int y) {
        addStandardInventorySlots(playerInventory, x, y);
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (!clickGhostSlot(slotId)) {
            super.clicked(slotId, button, input, player);
        }
    }
}
