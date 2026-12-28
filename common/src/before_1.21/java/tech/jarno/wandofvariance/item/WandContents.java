package tech.jarno.wandofvariance.item;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.menu.WandMenu;

/** Reads and writes the blocks a wand is set to, which are kept in the wand's NBT. */
public final class WandContents {

    private WandContents() {
    }

    public static SimpleContainer load(ItemStack wand) {
        NonNullList<ItemStack> items = NonNullList.withSize(WandMenu.CONTAINER_SIZE, ItemStack.EMPTY);
        CompoundTag tag = wand.getTagElement(WandOfVariance.MOD_ID);
        if (tag != null) {
            ContainerHelper.loadAllItems(tag, items);
        }
        return new SimpleContainer(items.toArray(ItemStack[]::new));
    }

    public static void save(ItemStack wand, Container contents) {
        if (contents.isEmpty()) {
            wand.removeTagKey(WandOfVariance.MOD_ID);
            return;
        }
        NonNullList<ItemStack> items = NonNullList.withSize(WandMenu.CONTAINER_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, contents.getItem(i));
        }
        ContainerHelper.saveAllItems(wand.getOrCreateTagElement(WandOfVariance.MOD_ID), items);
    }
}
