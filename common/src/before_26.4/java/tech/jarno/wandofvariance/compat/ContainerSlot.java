package tech.jarno.wandofvariance.compat;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;

/** A slot that shows an item in a container. Newer Minecraft versions want to know more about it. */
public abstract class ContainerSlot extends Slot {

    protected ContainerSlot(Container container, int index, int x, int y) {
        super(container, index, x, y);
    }
}
