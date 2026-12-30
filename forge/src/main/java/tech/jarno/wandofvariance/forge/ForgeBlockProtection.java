package tech.jarno.wandofvariance.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import tech.jarno.wandofvariance.forge.compat.BreakEventCompat;
import tech.jarno.wandofvariance.item.BlockProtection;

import java.util.List;

public class ForgeBlockProtection implements BlockProtection {

    @Override
    public boolean canBreak(Level level, Player player, BlockPos pos, BlockState state) {
        return BreakEventCompat.canBreak(level, player, pos, state);
    }

    /**
     * The same as Forge does for a block that's placed by hand (ForgeHooks.onPlaceItemIntoWorld): the event comes when the
     * new block is there, but before the blocks around it notice. If it's cancelled, the old block comes back.
     */
    @Override
    public boolean place(Level level, Player player, BlockPos pos, BlockState state) {
        level.captureBlockSnapshots = true;
        try {
            level.setBlock(pos, state, Block.UPDATE_ALL);
        } finally {
            level.captureBlockSnapshots = false;
        }
        List<BlockSnapshot> replaced = List.copyOf(level.capturedBlockSnapshots);
        level.capturedBlockSnapshots.clear();

        if (replaced.isEmpty() || ForgeEventFactory.onBlockPlace(player, replaced.get(0), Direction.UP)) {
            for (int i = replaced.size() - 1; i >= 0; i--) {
                level.restoringBlockSnapshots = true;
                replaced.get(i).restore(true, false);
                level.restoringBlockSnapshots = false;
            }
            return false;
        }
        for (BlockSnapshot snapshot : replaced) {
            BlockPos changed = snapshot.getPos();
            BlockState before = snapshot.getReplacedBlock(), after = level.getBlockState(changed);
            after.onPlace(level, changed, before, false);
            level.markAndNotifyBlock(changed, level.getChunkAt(changed), before, after, snapshot.getFlag(), 512);
        }
        return true;
    }
}
