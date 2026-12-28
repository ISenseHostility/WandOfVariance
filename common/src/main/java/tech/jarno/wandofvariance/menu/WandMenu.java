package tech.jarno.wandofvariance.menu;

import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import tech.jarno.wandofvariance.item.WandContents;
import tech.jarno.wandofvariance.item.WandItem;

/** The parts of the wand's menu that are the same on every Minecraft version. */
public abstract class WandMenu extends AbstractContainerMenu {

    // Where the blocks are kept in the wand. Wands from the first release (21.5.0) use the same numbers, so don't change them.
    public static final int REPLACE_SLOT = 36;
    public static final int FIRST_MIX_SLOT = 37;
    public static final int LAST_MIX_SLOT = 41;
    public static final int CONTAINER_SIZE = 42;

    // Position in the menu: 0 is the block to replace, 1 to 5 are the mix, the player's inventory comes after those
    private static final int FIRST_MIX_INDEX = 1;
    private static final int GHOST_SLOTS = 6;

    private final Container contents;
    private final ItemStack wand;
    private final InteractionHand hand;

    /**
     * Client side: shows the blocks of the wand the player is holding. The server sends them too, but on Forge they can
     * arrive before the menu is open, and then the slots would stay empty.
     */
    protected WandMenu(MenuType<?> menuType, int containerId, Inventory playerInventory) {
        this(menuType, containerId, playerInventory, WandContents.load(findWand(playerInventory.player)), ItemStack.EMPTY, InteractionHand.MAIN_HAND);
    }

    /** Server side: the menu for the wand in the player's hand. */
    protected WandMenu(MenuType<?> menuType, int containerId, Inventory playerInventory, InteractionHand hand) {
        this(menuType, containerId, playerInventory, WandContents.load(playerInventory.player.getItemInHand(hand)),
                playerInventory.player.getItemInHand(hand), hand);
    }

    private WandMenu(MenuType<?> menuType, int containerId, Inventory playerInventory, Container contents, ItemStack wand, InteractionHand hand) {
        super(menuType, containerId);
        this.contents = contents;
        this.wand = wand;
        this.hand = hand;

        addSlot(new GhostSlot(contents, REPLACE_SLOT, 26, 29));
        for (int slot = FIRST_MIX_SLOT; slot <= LAST_MIX_SLOT; slot++) {
            addSlot(new GhostSlot(contents, slot, 62 + (slot - FIRST_MIX_SLOT) * 18, 29));
        }
        addPlayerSlots(playerInventory, 8, 60);
    }

    /** The wand that opens its menu when the player holds two: the game tries the main hand first. */
    private static ItemStack findWand(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        return mainHand.getItem() instanceof WandItem ? mainHand : player.getOffhandItem();
    }

    /** Adds the player's 27 inventory slots and the hotbar below them. Called while the menu is being constructed. */
    protected abstract void addPlayerSlots(Inventory playerInventory, int x, int y);

    /** Copies the held block into a ghost slot, or clears the slot with an empty hand. Returns false for any other slot. */
    protected final boolean clickGhostSlot(int index) {
        if (index < 0 || index >= GHOST_SLOTS) {
            return false;
        }
        ItemStack carried = getCarried();
        if (carried.isEmpty() || carried.getItem() instanceof BlockItem) {
            setGhost(index, carried);
        }
        return true;
    }

    private void setGhost(int index, ItemStack stack) {
        slots.get(index).set(stack.isEmpty() ? ItemStack.EMPTY : new ItemStack(stack.getItem()));
        if (!wand.isEmpty()) {
            WandContents.save(wand, contents);
        }
    }

    /** Shift-clicking a block in the inventory adds it to the mix. The block itself stays where it is. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack stack = slots.get(index).getItem();
        if (index >= GHOST_SLOTS && stack.getItem() instanceof BlockItem) {
            for (int mixIndex = FIRST_MIX_INDEX; mixIndex < GHOST_SLOTS; mixIndex++) {
                if (!slots.get(mixIndex).hasItem()) {
                    setGhost(mixIndex, stack);
                    break;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /** Double-clicking a stack must not collect the ghost blocks, that would turn them into real ones. */
    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return !(target instanceof GhostSlot) && super.canTakeItemForPickAll(carried, target);
    }

    @Override
    public boolean stillValid(Player player) {
        return !wand.isEmpty() && player.getItemInHand(hand) == wand;
    }
}
