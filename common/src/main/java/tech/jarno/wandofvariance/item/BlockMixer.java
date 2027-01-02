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
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.compat.PlayerCompat;
import tech.jarno.wandofvariance.compat.RedstoneCompat;
import tech.jarno.wandofvariance.menu.WandMenu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

        List<BlockItem> mix = mix(contents);
        if (mix.isEmpty()) {
            notify(player, "no_setter_block");
            return InteractionResult.FAIL;
        }

        HitResult target = player.pick(range, 1.0F, false);
        if (target.getType() != HitResult.Type.BLOCK) {
            notify(player, "out_of_range");
            return InteractionResult.PASS;
        }

        BlockPos center = ((BlockHitResult) target).getBlockPos();
        List<BlockPos> positions = findBlocks(level, player, center, radius, toReplace);
        if (positions.isEmpty()) {
            notify(player, "no_replacable_block_targeted");
            return InteractionResult.FAIL;
        }

        // Like by hand, powder snow takes an empty bucket to pick up, and leaves one when it's placed
        boolean fillsBucket = toReplace instanceof SolidBucketItem;
        BlockProtection protection = WandOfVariance.blockProtection();
        // Claims and colonies mostly cover whole chunks, so after one refusal the wand leaves the rest of that chunk alone.
        // Asking about every block could mean a thousand refusals, and MineColonies makes players float after ten of them.
        Set<BlockPos> protectedChunks = new HashSet<>();
        boolean anyFits = false;
        for (BlockPos pos : positions) {
            BlockPos chunk = new BlockPos(pos.getX() >> 4, 0, pos.getZ() >> 4);
            // Replacing one block can break another, like the sugar cane above it
            if (protectedChunks.contains(chunk) || !BlockSwap.canReplace(level, player, pos, toReplace)) {
                continue;
            }
            BlockItem replacement = mix.get(player.getRandom().nextInt(mix.size()));
            if (replacement == toReplace) {
                anyFits = true;
                continue;
            }
            BlockState old = level.getBlockState(pos);
            BlockState fitting = BlockSwap.fit(level, pos, old, replacement);
            if (fitting == null) {
                continue;
            }
            boolean allowed = protection.canBreak(level, player, pos, old);
            if (allowed) {
                if (level.getBlockState(pos) != old) {
                    // Another mod did something with it when it was asked
                    continue;
                }
                int cost = BlockSwap.itemCount(fitting);
                if (!player.isCreative()) {
                    if (fillsBucket && !takeFromInventory(player, Items.BUCKET, 1)) {
                        notify(player, "no_buckets_left");
                        return InteractionResult.FAIL;
                    }
                    if (!takeFromInventory(player, replacement, cost)) {
                        if (fillsBucket) {
                            PlayerCompat.giveOrDrop(player, new ItemStack(Items.BUCKET));
                        }
                        notify(player, "no_replacer_blocks_left", new ItemStack(replacement).getHoverName());
                        return InteractionResult.FAIL;
                    }
                }
                allowed = protection.place(level, player, pos, fitting);
                if (!player.isCreative()) {
                    PlayerCompat.giveOrDrop(player, allowed ? new ItemStack(toReplace, BlockSwap.itemCount(old)) : new ItemStack(replacement, cost));
                    if (allowed ? replacement instanceof SolidBucketItem : fillsBucket) {
                        PlayerCompat.giveOrDrop(player, new ItemStack(Items.BUCKET));
                    }
                }
            }
            if (allowed) {
                anyFits = true;
                if (BlockSwap.reactsToPower(fitting)) {
                    RedstoneCompat.checkPower(level, pos);
                }
            } else if (pos.equals(center)) {
                notify(player, "cannot_build");
                return InteractionResult.FAIL;
            } else {
                protectedChunks.add(chunk);
            }
        }
        if (!protectedChunks.isEmpty()) {
            notify(player, anyFits ? "partly_protected" : "cannot_build");
            return anyFits ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        if (!anyFits) {
            notify(player, "no_fitting_block");
            return InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }

    /** The blocks to mix in. The same one can be in there more than once, which makes it that much more likely to be picked. */
    static List<BlockItem> mix(Container contents) {
        List<BlockItem> mix = new ArrayList<>();
        for (int slot = WandMenu.FIRST_MIX_SLOT; slot <= WandMenu.LAST_MIX_SLOT; slot++) {
            if (contents.getItem(slot).getItem() instanceof BlockItem blockItem) {
                mix.add(blockItem);
            }
        }
        return mix;
    }

    /**
     * Every matching block in the cube around the center, in random order so running out of blocks doesn't leave a straight
     * edge. Only the center itself comes first: if that one is protected, the wand doesn't have to try the others.
     */
    private static List<BlockPos> findBlocks(Level level, Player player, BlockPos center, int radius, Item toReplace) {
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (BlockSwap.canReplace(level, player, pos, toReplace)) {
                positions.add(pos.immutable());
            }
        }
        Collections.shuffle(positions);
        if (positions.remove(center)) {
            positions.add(0, center);
        }
        return positions;
    }

    /** Takes that many of the item from the player, or none at all if they don't have enough. */
    private static boolean takeFromInventory(Player player, Item item, int count) {
        Inventory inventory = player.getInventory();
        for (int taken = 0; taken < count; taken++) {
            int slot = findSlot(inventory, new ItemStack(item));
            if (slot == -1) {
                if (taken > 0) {
                    PlayerCompat.giveOrDrop(player, new ItemStack(item, taken));
                }
                return false;
            }
            inventory.getItem(slot).shrink(1);
        }
        return true;
    }

    /** The game itself doesn't look in the off hand. */
    private static int findSlot(Inventory inventory, ItemStack wanted) {
        int slot = inventory.findSlotMatchingItem(wanted);
        if (slot == -1 && ItemStack.matches(inventory.getItem(Inventory.SLOT_OFFHAND).copyWithCount(1), wanted)) {
            return Inventory.SLOT_OFFHAND;
        }
        return slot;
    }

    private static void notify(Player player, String message, Object... names) {
        PlayerCompat.showAboveHotbar(player, Component.translatable("notification.wandofvariance." + message, names).withStyle(ChatFormatting.RED));
    }
}
