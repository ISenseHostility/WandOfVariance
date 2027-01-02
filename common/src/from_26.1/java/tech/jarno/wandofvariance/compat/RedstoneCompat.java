package tech.jarno.wandofvariance.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Newer Minecraft versions want to know which way redstone power goes instead of where it comes from. */
public final class RedstoneCompat {

    private RedstoneCompat() {
    }

    /** Lets the block at this spot look for redstone power around it, as if something next to it changed. */
    public static void checkPower(Level level, BlockPos pos) {
        level.neighborChanged(pos, level.getBlockState(pos).getBlock(), null);
    }
}
