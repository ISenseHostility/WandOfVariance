package tech.jarno.wandofvariance.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Asks other mods, such as the ones for claims and colonies, whether a player can change a block. Every loader has its own
 * events for that, the same ones as when the player breaks or places a block by hand.
 */
public interface BlockProtection {

    /** Whether the player can break the block that's there now. */
    boolean canBreak(Level level, Player player, BlockPos pos, BlockState state);

    /** Puts the new block there. Returns false if the player can't place it, and then the old one is still there. */
    boolean place(Level level, Player player, BlockPos pos, BlockState state);
}
