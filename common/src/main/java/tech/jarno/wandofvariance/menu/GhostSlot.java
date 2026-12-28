package tech.jarno.wandofvariance.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import tech.jarno.wandofvariance.compat.ContainerSlot;

/** Shows a block the wand is set to. It's only a picture of the block: nothing goes in and nothing can be taken out. */
public class GhostSlot extends ContainerSlot {

    public GhostSlot(Container container, int index, int x, int y) {
        super(container, index, x, y);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return stack.getItem() instanceof BlockItem;
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
