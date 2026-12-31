package tech.jarno.wandofvariance.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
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

    /**
     * What blocks remember after they've been used, even when nothing is in them any more. The names are different on some
     * versions. Fuel, experience and the like aren't in here, because the player would lose those.
     */
    private static final List<String> LEFTOVERS = List.of(
            "TransferCooldown", // hoppers, which have this as soon as they're placed
            "CookTimeTotal", "cooking_total_time", "lit_total_time", // furnaces
            "total_brew_time", "total_fuel", "speed_multiplier", // brewing stands, and furnaces too
            "CookingTimes", "CookingTotalTimes", // campfires
            "last_interacted_slot", // chiseled bookshelves
            "IsPlaying", "RecordStartTick", "TickCount", // jukeboxes
            "OutputSignal"); // comparators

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
        BlockState turned = turnLike(old, state);
        BlockState fitting = fit(level, pos, old, turned);
        // Some blocks can only stay there in their normal direction, like an amethyst cluster on the floor
        return fitting == null && turned != state ? fit(level, pos, old, state) : fitting;
    }

    private static BlockState fit(Level level, BlockPos pos, BlockState old, BlockState state) {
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

    /**
     * Points the new block where the old one does, if it can. Minecraft only copies a direction between blocks that can face
     * the same ways, so not from a barrel, which can also face up and down, to a furnace.
     */
    private static BlockState turnLike(BlockState old, BlockState state) {
        Property<Direction> from = facing(old), to = facing(state);
        return from != null && to != null && to.getPossibleValues().contains(old.getValue(from)) ? state.setValue(to, old.getValue(from)) : state;
    }

    @SuppressWarnings("unchecked")
    private static Property<Direction> facing(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("facing") && property.getValueClass() == Direction.class) {
                return (Property<Direction>) property;
            }
        }
        return null;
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
        return empty == null || !contents(blockEntity, level).equals(contents(empty, level));
    }

    private static CompoundTag contents(BlockEntity blockEntity, Level level) {
        CompoundTag tag = BlockEntityCompat.save(blockEntity, level);
        LEFTOVERS.forEach(tag::remove);
        return tag;
    }
}
