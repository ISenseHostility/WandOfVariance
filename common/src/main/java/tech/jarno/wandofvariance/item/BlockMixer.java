package tech.jarno.wandofvariance.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import tech.jarno.wandofvariance.compat.PlayerCompat;
import tech.jarno.wandofvariance.menu.WandMenu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What casting the wand does: swaps one kind of block around the targeted spot for a random mix of others. */
public final class BlockMixer {

    private BlockMixer() {
    }

    /** Only call this on the server. */
    public static InteractionResult cast(Level level, Player player, ItemStack wand, int range, int radius) {
        if (!player.mayBuild()) {
            notify(player, "cannot_build");
            return InteractionResult.FAIL;
        }
        Container contents = WandContents.load(wand);

        Item toReplace = contents.getItem(WandMenu.REPLACE_SLOT).getItem();
        if (toReplace == Items.AIR) {
            notify(player, "no_replacer_block");
            return InteractionResult.FAIL;
        }

        // The same block can be in the mix more than once, which makes it that much more likely to be picked
        List<BlockItem> mix = new ArrayList<>();
        for (int slot = WandMenu.FIRST_MIX_SLOT; slot <= WandMenu.LAST_MIX_SLOT; slot++) {
            if (contents.getItem(slot).getItem() instanceof BlockItem blockItem) {
                mix.add(blockItem);
            }
        }
        if (mix.isEmpty()) {
            notify(player, "no_setter_block");
            return InteractionResult.FAIL;
        }

        HitResult target = player.pick(range, 1.0F, false);
        if (target.getType() != HitResult.Type.BLOCK) {
            notify(player, "out_of_range");
            return InteractionResult.PASS;
        }

        List<BlockPos> positions = findBlocks(level, player, ((BlockHitResult) target).getBlockPos(), radius, toReplace);
        if (positions.isEmpty()) {
            notify(player, "no_replacable_block_targeted");
            return InteractionResult.FAIL;
        }

        boolean anyFits = false;
        for (BlockPos pos : positions) {
            // Replacing one block can break another, like the sugar cane above it
            if (!BlockSwap.canReplace(level, player, pos, toReplace)) {
                continue;
            }
            BlockItem replacement = mix.get(player.getRandom().nextInt(mix.size()));
            if (replacement == toReplace) {
                anyFits = true;
                continue;
            }
            BlockState old = level.getBlockState(pos);
            BlockState fitting = BlockSwap.fit(level, pos, old, replacement.getBlock());
            if (fitting == null) {
                continue;
            }
            anyFits = true;
            if (!player.isCreative() && !payWithInventory(player, replacement, BlockSwap.itemCount(fitting), toReplace, BlockSwap.itemCount(old))) {
                notify(player, "no_replacer_blocks_left");
                return InteractionResult.FAIL;
            }
            level.setBlock(pos, fitting, 3);
        }
        if (!anyFits) {
            notify(player, "no_fitting_block");
            return InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }

    /** Every matching block in the cube around the center, in random order so running out of blocks doesn't leave a straight edge. */
    private static List<BlockPos> findBlocks(Level level, Player player, BlockPos center, int radius, Item toReplace) {
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (BlockSwap.canReplace(level, player, pos, toReplace)) {
                positions.add(pos.immutable());
            }
        }
        Collections.shuffle(positions);
        return positions;
    }

    /** Takes what the new block is made of from the player and hands them what the old one was made of. */
    private static boolean payWithInventory(Player player, Item replacement, int cost, Item replaced, int refund) {
        Inventory inventory = player.getInventory();
        for (int paid = 0; paid < cost; paid++) {
            int slot = inventory.findSlotMatchingItem(new ItemStack(replacement));
            if (slot == -1) {
                if (paid > 0) {
                    PlayerCompat.giveOrDrop(player, new ItemStack(replacement, paid));
                }
                return false;
            }
            inventory.getItem(slot).shrink(1);
        }
        PlayerCompat.giveOrDrop(player, new ItemStack(replaced, refund));
        return true;
    }

    private static void notify(Player player, String message) {
        PlayerCompat.showAboveHotbar(player, Component.translatable("notification.wandofvariance." + message).withStyle(ChatFormatting.RED));
    }
}
