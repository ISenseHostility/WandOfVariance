package tech.jarno.wandofvariance.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluids;
import tech.jarno.wandofvariance.compat.BlockEntityCompat;

import java.util.List;
import java.util.Set;

/** The rules for swapping one block for another without creating or destroying anything. */
final class BlockSwap {

    /** Properties that count how many items a block is made of: candles, sea pickles, turtle eggs, snow, petals and leaf litter. */
    private static final Set<String> AMOUNTS = Set.of("candles", "pickles", "eggs", "layers", "flower_amount", "segment_amount");

    private static final List<IntegerProperty> FILL_LEVELS = List.of(BlockStateProperties.LEVEL_COMPOSTER,
            BlockStateProperties.LEVEL_HONEY, BlockStateProperties.RESPAWN_ANCHOR_CHARGES);

    private BlockSwap() {
    }

    /** Whether the block at this spot is the one to replace, and the player gets back exactly what was there. */
    static boolean canReplace(Level level, Player player, BlockPos pos, Item toReplace) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock().asItem() == toReplace
                && !isHalf(state)
                && !isFilled(state, toReplace)
                && !(state.hasProperty(BlockStateProperties.BITES) && state.getValue(BlockStateProperties.BITES) > 0)
                && !(state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED))
                && level.mayInteract(player, pos)
                && !holdsData(level, pos, state);
    }

    /** The new block with the direction and shape of the old one, or null if it can't stay there. */
    static BlockState fit(Level level, BlockPos pos, BlockState old, BlockItem replacement) {
        BlockState state = blockFor(old, replacement).withPropertiesOf(old);
        if (isHalf(state)) {
            return null;
        }
        if (state.hasProperty(BlockStateProperties.PERSISTENT)) {
            // Like leaves a player places, which never decay
            state = state.setValue(BlockStateProperties.PERSISTENT, true);
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            // Sea pickles and coral come with water, which must only be there if it already was
            state = state.setValue(BlockStateProperties.WATERLOGGED, old.getFluidState().getType() == Fluids.WATER);
        }
        // Connects fences, walls and the like to the blocks around them
        state = Block.updateFromNeighbourShapes(state, level, pos);
        return !state.isAir() && state.canSurvive(level, pos) ? state : null;
    }

    /** Torches, signs, banners and the like have another block for on a wall. A block on a wall is replaced by one that hangs there too. */
    private static Block blockFor(BlockState old, BlockItem replacement) {
        Block standing = replacement.getBlock();
        if (!(replacement instanceof StandingAndWallBlockItem) || !isOnWall(old.getBlock())) {
            return standing;
        }
        // Hanging signs are turned a quarter from everything else on a wall, so they only go with each other
        boolean hangingSign = old.getBlock() instanceof WallHangingSignBlock;
        return BuiltInRegistries.BLOCK.stream()
                .filter(block -> block.asItem() == replacement && isOnWall(block) && block instanceof WallHangingSignBlock == hangingSign)
                .findFirst().orElse(standing);
    }

    private static boolean isOnWall(Block block) {
        return block.asItem() instanceof StandingAndWallBlockItem item && item.getBlock() != block
                && block.defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING);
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

    /** Doors, beds and tall plants are one item but two blocks, and so is pale moss carpet that grows up a wall. */
    private static boolean isHalf(BlockState state) {
        return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART)
                // Scaffolding has the same property, but is always one item
                || state.hasProperty(BlockStateProperties.BOTTOM) && !state.getValue(BlockStateProperties.BOTTOM)
                && !state.hasProperty(BlockStateProperties.STABILITY_DISTANCE);
    }

    /** Whether there's something in the block that the player wouldn't get back: water, compost, honey or glowstone. */
    private static boolean isFilled(BlockState state, Item item) {
        // A filled cauldron is another block than an empty one, but has the same item
        return state.getBlock() instanceof AbstractCauldronBlock && item instanceof BlockItem empty && state.getBlock() != empty.getBlock()
                || FILL_LEVELS.stream().anyMatch(level -> state.hasProperty(level) && state.getValue(level) > 0);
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
