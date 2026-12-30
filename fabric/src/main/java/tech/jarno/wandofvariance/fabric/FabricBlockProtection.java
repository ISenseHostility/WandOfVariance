package tech.jarno.wandofvariance.fabric;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import tech.jarno.wandofvariance.item.BlockProtection;

/** Fabric only has an event for breaking blocks, not for placing them. Claim mods listen to it. */
public class FabricBlockProtection implements BlockProtection {

    @Override
    public boolean canBreak(Level level, Player player, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        boolean allowed = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, blockEntity);
        if (!allowed) {
            PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(level, player, pos, state, blockEntity);
        }
        return allowed;
    }

    @Override
    public boolean place(Level level, Player player, BlockPos pos, BlockState state) {
        return level.setBlock(pos, state, Block.UPDATE_ALL);
    }
}
