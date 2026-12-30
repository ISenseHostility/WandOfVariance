package tech.jarno.wandofvariance.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;
import tech.jarno.wandofvariance.item.BlockProtection;

import java.lang.reflect.Constructor;
import java.util.List;

public class NeoForgeBlockProtection implements BlockProtection {

    private final Constructor<? extends BlockEvent> breakEvent = findBreakEvent();

    /** NeoForge renamed this event during Minecraft 26.1.2, and the jar for 26.1 has to run on NeoForge from before and after that. */
    private static Constructor<? extends BlockEvent> findBreakEvent() {
        ReflectiveOperationException missing = null;
        for (String name : List.of("block.BreakBlockEvent", "BlockEvent$BreakEvent")) {
            try {
                return Class.forName(BlockEvent.class.getPackageName() + "." + name).asSubclass(BlockEvent.class)
                        .getConstructor(Level.class, BlockPos.class, BlockState.class, Player.class);
            } catch (ReflectiveOperationException e) {
                missing = e;
            }
        }
        throw new IllegalStateException("This version of NeoForge has no event for breaking blocks that Wand of Variance knows", missing);
    }

    @Override
    public boolean canBreak(Level level, Player player, BlockPos pos, BlockState state) {
        BlockEvent event;
        try {
            event = breakEvent.newInstance(level, pos, state, player);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Can't ask other mods whether a block can be replaced", e);
        }
        return !(NeoForge.EVENT_BUS.post(event) instanceof ICancellableEvent asked && asked.isCanceled());
    }

    /**
     * The same as NeoForge does for a block that's placed by hand (CommonHooks.onPlaceItemIntoWorld): the event comes when
     * the new block is there, but before the blocks around it notice. If it's cancelled, the old block comes back.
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

        if (replaced.isEmpty() || EventHooks.onBlockPlace(player, replaced.get(0), Direction.UP)) {
            for (int i = replaced.size() - 1; i >= 0; i--) {
                level.restoringBlockSnapshots = true;
                replaced.get(i).restore(Block.UPDATE_CLIENTS);
                level.restoringBlockSnapshots = false;
            }
            return false;
        }
        for (BlockSnapshot snapshot : replaced) {
            BlockPos changed = snapshot.getPos();
            BlockState before = snapshot.getState(), after = level.getBlockState(changed);
            after.onPlace(level, changed, before, false);
            level.markAndNotifyBlock(changed, level.getChunkAt(changed), before, after, snapshot.getFlags(), 512);
        }
        return true;
    }
}
