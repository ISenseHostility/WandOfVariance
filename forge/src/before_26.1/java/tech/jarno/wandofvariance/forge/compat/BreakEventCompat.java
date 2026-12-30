package tech.jarno.wandofvariance.forge.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;

/** Forge for Minecraft 26.1 has other events than before. */
public final class BreakEventCompat {

    private BreakEventCompat() {
    }

    public static boolean canBreak(Level level, Player player, BlockPos pos, BlockState state) {
        return !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player));
    }
}
