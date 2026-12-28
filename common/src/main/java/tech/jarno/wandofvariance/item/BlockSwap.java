package tech.jarno.wandofvariance.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import tech.jarno.wandofvariance.compat.BlockEntityCompat;

import java.util.Set;

/** The rules for swapping one block for another without creating or destroying anything. */
final class BlockSwap {

    /** Properties that count how many items a block is made of: candles, sea pickles, turtle eggs, snow, petals and leaf litter. */
    private static final Set<String> AMOUNTS = Set.of("candles", "pickles", "eggs", "layers", "flower_amount", "segment_amount");

    private BlockSwap() {
    }

    /** Whether the block at this spot is the one to replace, and the player gets back exactly what was there. */
    static boolean canReplace(Level level, Player player, BlockPos pos, Item toReplace) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock().asItem() == toReplace
                && !isHalf(state)
                && !(state.hasProperty(BlockStateProperties.BITES) && state.getValue(BlockStateProperties.BITES) > 0)
                && !(state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED))
                && level.mayInteract(player, pos)
                && !holdsData(level, pos, state);
    }

    /** The new block with the direction and shape of the old one, or null if it can't stay there. */
    static BlockState fit(Level level, BlockPos pos, BlockState old, Block block) {
        BlockState state = block.withPropertiesOf(old);
        if (isHalf(state)) {
            return null;
        }
        if (state.hasProperty(BlockStateProperties.PERSISTENT)) {
            // Like leaves a player places, which never decay
            state = state.setValue(BlockStateProperties.PERSISTENT, true);
        }
        // Connects fences, walls and the like to the blocks around them
        state = Block.updateFromNeighbourShapes(state, level, pos);
        return !state.isAir() && state.canSurvive(level, pos) ? state : null;
    }

    /** How many items a block is made of, such as two for a double slab. */
    static int itemCount(BlockState state) {
        if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
            return state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1;
        }
        if (state.getBlock() instanceof MultifaceBlock) {
            int faces = 0;
            for (Direction direction : Direction.values()) {
                if (MultifaceBlock.hasFace(state, direction)) faces++;
            }
            return Math.max(1, faces);
        }
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty amount && AMOUNTS.contains(property.getName())) {
                return Math.max(1, state.getValue(amount));
            }
        }
        return 1;
    }

    /** Doors, beds and tall plants are one item but two blocks. */
    private static boolean isHalf(BlockState state) {
        return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART);
    }

    /** Whether the block has something a new one doesn't, such as items, the text on a sign or the pattern of a banner. */
    private static boolean holdsData(Level level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null || !(state.getBlock() instanceof EntityBlock block)) {
            return false;
        }
        BlockEntity empty = block.newBlockEntity(pos, state);
        return empty == null || !BlockEntityCompat.save(blockEntity, level).equals(BlockEntityCompat.save(empty, level));
    }
}
