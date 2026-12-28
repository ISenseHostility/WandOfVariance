package tech.jarno.wandofvariance.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Minecraft 1.21 needs the registries to save a block entity. */
public final class BlockEntityCompat {

    private BlockEntityCompat() {
    }

    /** Everything the block entity holds, without its type and position. */
    public static CompoundTag save(BlockEntity blockEntity, Level level) {
        return blockEntity.saveWithoutMetadata(level.registryAccess());
    }
}
