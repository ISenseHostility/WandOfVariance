package tech.jarno.wandofvariance.item;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import tech.jarno.wandofvariance.menu.WandMenu;

import java.util.ArrayList;
import java.util.List;

/** Reads and writes the blocks a wand is set to, which are kept in the wand's container component. */
public final class WandContents {

    private WandContents() {
    }

    public static SimpleContainer load(ItemStack wand) {
        NonNullList<ItemStack> items = NonNullList.withSize(WandMenu.CONTAINER_SIZE, ItemStack.EMPTY);
        wand.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return new SimpleContainer(items.toArray(ItemStack[]::new));
    }

    public static void save(ItemStack wand, Container contents) {
        if (contents.isEmpty()) {
            wand.remove(DataComponents.CONTAINER);
            return;
        }
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < contents.getContainerSize(); i++) {
            items.add(contents.getItem(i));
        }
        wand.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }
}
