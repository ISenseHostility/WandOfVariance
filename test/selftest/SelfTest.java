package tech.jarno.wandofvariance.item;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.WallSide;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.compat.BlockEntityCompat;
import tech.jarno.wandofvariance.menu.ModMenus;
import tech.jarno.wandofvariance.menu.WandOfVarianceMenu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Uses the wand on a real server and checks what happens. servertest.py adds this class to a copy of the mod, so it is
 * never part of the released jars. It has to compile on every Minecraft version the mod supports.
 */
public final class SelfTest {

    /** How many checks there are, so that one that silently stops running counts as a failure. Raise it with every new check. */
    private static final int CHECKS = 120;

    private static final BlockPos TOP = new BlockPos(0, 186, 0);
    /** Blocks in range of a cast at TOP with the default radius of 5: 11 x 11 wide, and the 6 layers that aren't air. */
    private static final int IN_RANGE = 11 * 11 * 6;

    // What clicked() calls the kinds of clicks
    private static final int PICKUP = 0, QUICK_MOVE = 1, PICKUP_ALL = 6;

    private static int passed, failed;

    // StandInClaims registers these with the events of the loader, like a claim mod would
    static boolean asksToPlace;
    private static Predicate<BlockPos> canBreak = pos -> true, canPlace = pos -> true;
    private static int breaksAsked, placesAsked, refusals;
    private static boolean askedRight;

    static boolean askedToBreak(Level level, BlockPos pos, BlockState state) {
        breaksAsked++;
        askedRight &= state == level.getBlockState(pos) && state.getBlock() == Blocks.STONE;
        boolean allowed = canBreak.test(pos);
        if (!allowed) refusals++;
        return allowed;
    }

    static boolean askedToPlace(Level level, BlockPos pos, BlockState state) {
        placesAsked++;
        askedRight &= state.getBlock() == Blocks.COBBLESTONE;
        boolean allowed = canPlace.test(pos);
        if (!allowed) refusals++;
        return allowed;
    }

    private static void check(String what, boolean ok, Object found) {
        if (ok) passed++; else failed++;
        System.out.println("[SELFTEST] " + (ok ? "ok   " : "FAIL ") + what + "  (" + found + ")");
    }

    public static void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                level.setChunkForced(x, z, true);
            }
        }
        // Dropped items are only found once the chunks are ticking
        background(() -> {
            Thread.sleep(2500);
            server.execute(() -> testAndStop(server));
        });
    }

    private static void testAndStop(MinecraftServer server) {
        try {
            testAll(server.overworld());
            if (passed + failed != CHECKS) {
                check("number of checks", false, passed + failed + " ran, expected " + CHECKS);
            }
        } catch (Throwable t) {
            check("no exceptions", false, t);
            t.printStackTrace(System.out);
        }
        System.out.println("[SELFTEST] DONE passed=" + passed + " failed=" + failed);
        if (System.getenv("SELFTEST_CLIENT") == null) {
            server.halt(false);
        } else {
            background(() -> testClient(server));
        }
    }

    private static void testAll(ServerLevel level) throws Exception {
        ServerPlayer player = fakePlayer(level);
        player.setPos(0.5, TOP.getY() + 4, 0.5);

        testItem(level, player);
        testCasting(level, player);
        testShapes(level, player);
        testSwitchedOn(level, player);
        testBuckets(level, player);
        testLeftAlone(level, player);
        testEmptied(level, player);
        testProtection(level, player);
        for (InteractionHand hand : InteractionHand.values()) {
            testMenu(player, hand);
        }
    }

    private static void testItem(ServerLevel level, ServerPlayer player) throws Exception {
        check("default config", WandOfVariance.config().wandRange == 100 && WandOfVariance.config().wandRadius == 5,
                WandOfVariance.config().wandRange + ", " + WandOfVariance.config().wandRadius);
        String id = String.valueOf(BuiltInRegistries.ITEM.getKey(newWand().getItem()));
        check("item id", id.equals("wandofvariance:wand_of_variance"), id);

        CreativeModeTab tools = null;
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            if (BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab).getPath().equals("tools_and_utilities")) tools = tab;
        }
        tools.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
        long shown = tools.getDisplayItems().stream().filter(stack -> stack.getItem() == newWand().getItem()).count();
        check("in the creative tab once", shown == 1, shown);

        CraftingMenu table = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(level, TOP));
        table.getSlot(2).set(new ItemStack(Items.NETHER_STAR));
        table.getSlot(5).set(new ItemStack(Items.NETHERITE_SCRAP));
        table.getSlot(8).set(new ItemStack(Items.STICK));
        ItemStack crafted = table.getSlot(0).getItem();
        check("recipe", crafted.getItem() == newWand().getItem() && crafted.getCount() == 1, crafted);

        // The whole tooltip, so this also fails when Minecraft adds its own list of the blocks
        String how = "tooltip.wandofvariance.press";
        List<String> lines = tooltip(newWand(), player);
        check("tooltip of a new wand", lines.equals(List.of(how)), lines);
        lines = tooltip(wand(Items.STONE, Items.COBBLESTONE, Items.ANDESITE, Items.COBBLESTONE, Items.STICK), player);
        check("tooltip shows the mix", lines.equals(List.of(how, "tooltip.wandofvariance.replaces Stone", "tooltip.wandofvariance.mix",
                "tooltip.wandofvariance.mix_blocks Cobblestone 2", "tooltip.wandofvariance.mix_block Andesite")), lines);
    }

    /** The lines below the name, as their key in the language file and what's filled in. Servers don't have the mod's texts on every loader. */
    private static List<String> tooltip(ItemStack stack, Player player) throws Exception {
        for (Method method : ItemStack.class.getMethods()) {
            Class<?>[] types = method.getParameterTypes();
            int count = types.length;
            if (method.getReturnType() != List.class || count < 2 || types[count - 2] != Player.class || types[count - 1] != TooltipFlag.class) {
                continue;
            }
            // Minecraft 1.21 and newer want to know more about the world first
            Object lines = count == 2 ? method.invoke(stack, player, TooltipFlag.NORMAL)
                    : method.invoke(stack, types[0].getField("EMPTY").get(null), player, TooltipFlag.NORMAL);
            List<String> found = new ArrayList<>();
            for (Object line : ((List<?>) lines).subList(1, ((List<?>) lines).size())) {
                StringBuilder text = new StringBuilder();
                if (((Component) line).getContents() instanceof TranslatableContents contents) {
                    text.append(contents.getKey());
                    for (Object filledIn : contents.getArgs()) {
                        text.append(' ').append(filledIn instanceof Component name ? name.getString() : filledIn);
                    }
                } else {
                    text.append(((Component) line).getString());
                }
                found.add(text.toString());
            }
            return found;
        }
        throw new IllegalStateException("Items have no tooltip");
    }

    private static void testCasting(ServerLevel level, ServerPlayer player) {
        InteractionHand main = InteractionHand.MAIN_HAND, off = InteractionHand.OFF_HAND;
        lookDown(player, true);

        // Creative
        player.setGameMode(GameType.CREATIVE);
        buildStone(level);
        player.setItemInHand(main, wand(Items.STONE, Items.COBBLESTONE, Items.ANDESITE, Items.MOSSY_COBBLESTONE));
        InteractionResult result = cast(level, player, main);
        Map<Block, Integer> inRange = blocks(level, true), outside = blocks(level, false);
        check("creative cast works", player.isCreative() && result == InteractionResult.SUCCESS, result);
        check("creative cast replaces everything in range", !inRange.containsKey(Blocks.STONE) && inRange.size() == 3
                && inRange.values().stream().mapToInt(i -> i).sum() == IN_RANGE, inRange);
        check("creative cast leaves the rest alone", outside.size() == 1 && outside.containsKey(Blocks.STONE), outside);
        result = cast(level, player, main);
        check("nothing left to replace", result == InteractionResult.FAIL, result);

        // Survival. The replaced block can be in the mix, and is free then
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        buildStone(level);
        player.setItemInHand(main, wand(Items.STONE, Items.STONE));
        result = cast(level, player, main);
        check("replaced block in the mix is free", result == InteractionResult.SUCCESS
                && blocks(level, true).get(Blocks.STONE) == IN_RANGE, result);

        player.setItemInHand(main, wand(Items.STONE, Items.COBBLESTONE, Items.ANDESITE));
        player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 40));
        player.getInventory().setItem(11, new ItemStack(Items.ANDESITE, 40));
        result = cast(level, player, main);
        int cobblestone = owned(player, Items.COBBLESTONE), andesite = owned(player, Items.ANDESITE);
        int replaced = IN_RANGE - blocks(level, true).get(Blocks.STONE);
        check("survival cast stops when a block runs out", result == InteractionResult.FAIL && (cobblestone == 0 || andesite == 0),
                result + ", " + cobblestone + " and " + andesite + " left");
        check("survival cast trades one for one", replaced > 0 && replaced == 80 - cobblestone - andesite
                && replaced == owned(player, Items.STONE), replaced + " replaced, " + owned(player, Items.STONE) + " stone back");

        // A full inventory, with the wand in the off hand
        buildStone(level);
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }
        player.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 64));
        player.setItemInHand(off, wand(Items.STONE, Items.COBBLESTONE));
        // The client test runs in a world that still has the drops of the server test
        level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(20)).forEach(ItemEntity::discard);
        cast(level, player, off);
        int dropped = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6)).stream()
                .filter(entity -> entity.getItem().getItem() == Items.STONE).mapToInt(entity -> entity.getItem().getCount()).sum();
        check("full inventory drops the old blocks", dropped > 0 && dropped + owned(player, Items.STONE) == 64,
                dropped + " dropped, " + owned(player, Items.STONE) + " kept");
        player.setItemInHand(off, ItemStack.EMPTY);

        // Blocks in the off hand count too, after the ones in the inventory
        buildStone(level);
        player.getInventory().clearContent();
        player.setItemInHand(main, wand(Items.STONE, Items.COBBLESTONE));
        player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 10));
        player.setItemInHand(off, new ItemStack(Items.COBBLESTONE, 30));
        cast(level, player, main);
        replaced = blocks(level, true).getOrDefault(Blocks.COBBLESTONE, 0);
        check("blocks in the off hand are used", replaced == 40 && owned(player, Items.STONE) == 40 && owned(player, Items.COBBLESTONE) == 0
                && player.getItemInHand(off).isEmpty(), replaced + " replaced, " + owned(player, Items.STONE) + " stone back");
        buildStone(level);
        player.getInventory().clearContent();
        player.setItemInHand(main, wand(Items.STONE, Items.COBBLESTONE));
        player.setItemInHand(off, new ItemStack(Items.ANDESITE, 30));
        cast(level, player, main);
        check("other blocks in the off hand are left alone", player.getItemInHand(off).getCount() == 30
                && blocks(level, true).equals(Map.of(Blocks.STONE, IN_RANGE)), player.getItemInHand(off));
        player.setItemInHand(off, ItemStack.EMPTY);

        // Casts that can't work
        lookDown(player, false);
        player.setItemInHand(main, wand(Items.STONE, Items.COBBLESTONE));
        result = cast(level, player, main);
        check("aiming at the sky does nothing", result == InteractionResult.PASS, result);
        lookDown(player, true);
        player.setItemInHand(main, newWand());
        result = cast(level, player, main);
        check("new wand does nothing", result == InteractionResult.FAIL, result);
        player.setItemInHand(main, wand(Items.STONE));
        result = cast(level, player, main);
        check("empty mix does nothing", result == InteractionResult.FAIL, result);
        player.setItemInHand(main, wand(Items.STONE, Items.STICK));
        result = cast(level, player, main);
        check("item that isn't a block does nothing", result == InteractionResult.FAIL, result);
        player.setItemInHand(main, ItemStack.EMPTY);
    }

    /** Blocks with a direction or shape keep it, and blocks made of more than one item cost and give back that many. */
    private static void testShapes(ServerLevel level, ServerPlayer player) {
        BlockPos pos = TOP.above();
        player.setGameMode(GameType.SURVIVAL);

        BlockState stairs = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
                .setValue(BlockStateProperties.HALF, Half.TOP);
        BlockState found = swapOne(level, player, stairs, Items.STONE_BRICK_STAIRS, Items.COBBLESTONE_STAIRS, 1);
        check("stairs keep their direction", found == Blocks.COBBLESTONE_STAIRS.withPropertiesOf(stairs), found);

        BlockState log = Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        found = swapOne(level, player, log, Items.OAK_LOG, Items.SPRUCE_LOG, 1);
        check("logs keep their direction", found == Blocks.SPRUCE_LOG.withPropertiesOf(log), found);

        BlockState slab = Blocks.COBBLESTONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE);
        found = swapOne(level, player, slab, Items.COBBLESTONE_SLAB, Items.ANDESITE_SLAB, 2);
        check("double slab stays double", found == Blocks.ANDESITE_SLAB.withPropertiesOf(slab), found);
        check("double slab trades two for two", owned(player, Items.ANDESITE_SLAB) == 0 && owned(player, Items.COBBLESTONE_SLAB) == 2,
                owned(player, Items.ANDESITE_SLAB) + " left, " + owned(player, Items.COBBLESTONE_SLAB) + " back");

        found = swapOne(level, player, slab, Items.COBBLESTONE_SLAB, Items.ANDESITE_SLAB, 1);
        check("one slab is not enough for a double slab", found == slab && owned(player, Items.ANDESITE_SLAB) == 1
                && owned(player, Items.COBBLESTONE_SLAB) == 0, found + ", " + owned(player, Items.ANDESITE_SLAB) + " left");

        found = swapOne(level, player, slab, Items.COBBLESTONE_SLAB, Items.ANDESITE, 1);
        check("double slab gives two slabs back", found.getBlock() == Blocks.ANDESITE && owned(player, Items.COBBLESTONE_SLAB) == 2,
                owned(player, Items.COBBLESTONE_SLAB) + " back");

        // Stairs and trapdoors have another word for their upper half than slabs
        BlockState upperSlab = slab.setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
        found = swapOne(level, player, upperSlab, Items.COBBLESTONE_SLAB, Items.STONE_BRICK_STAIRS, 1);
        check("stairs are upside down like the upper slab", found.getBlock() == Blocks.STONE_BRICK_STAIRS
                && found.getValue(BlockStateProperties.HALF) == Half.TOP, found);
        found = swapOne(level, player, stairs, Items.STONE_BRICK_STAIRS, Items.COBBLESTONE_SLAB, 1);
        check("slab is as high as the upside down stairs", found == upperSlab && owned(player, Items.STONE_BRICK_STAIRS) == 1, found);
        found = swapOne(level, player, stairs.setValue(BlockStateProperties.HALF, Half.BOTTOM), Items.STONE_BRICK_STAIRS, Items.COBBLESTONE_SLAB, 1);
        check("slab is as low as the normal stairs", found == Blocks.COBBLESTONE_SLAB.defaultBlockState(), found);
        found = swapOne(level, player, slab, Items.COBBLESTONE_SLAB, Items.STONE_BRICK_STAIRS, 1);
        check("stairs for a double slab are the normal way up", found == Blocks.STONE_BRICK_STAIRS.defaultBlockState(), found);

        BlockState candles = Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3);
        found = swapOne(level, player, candles, Items.CANDLE, Items.SEA_PICKLE, 1);
        check("three candles give three back", found.getBlock() == Blocks.SEA_PICKLE && owned(player, Items.CANDLE) == 3
                && owned(player, Items.SEA_PICKLE) == 0, found + ", " + owned(player, Items.CANDLE) + " back");

        // These can't all face the same ways: barrels and observers can face up and down too, and hoppers down but not up
        BlockState barrel = Blocks.BARREL.defaultBlockState();
        found = swapOne(level, player, barrel.setValue(BlockStateProperties.FACING, Direction.EAST), Items.BARREL, Items.FURNACE, 1);
        check("furnace faces the same way as the barrel", found.getBlock() == Blocks.FURNACE
                && found.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST, found);
        found = swapOne(level, player, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST),
                Items.FURNACE, Items.OBSERVER, 1);
        check("observer faces the same way as the furnace", found.getBlock() == Blocks.OBSERVER
                && found.getValue(BlockStateProperties.FACING) == Direction.WEST, found);
        found = swapOne(level, player, barrel.setValue(BlockStateProperties.FACING, Direction.UP), Items.BARREL, Items.FURNACE, 1);
        check("furnace can't face up", found == Blocks.FURNACE.defaultBlockState(), found);
        found = swapOne(level, player, barrel.setValue(BlockStateProperties.FACING, Direction.SOUTH), Items.BARREL, Items.HOPPER, 1);
        check("hopper faces the same way as the barrel", found.getBlock() == Blocks.HOPPER
                && found.getValue(BlockStateProperties.FACING_HOPPER) == Direction.SOUTH, found);
        // There's nothing behind it, so it can only stand on the floor
        found = swapOne(level, player, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST),
                Items.FURNACE, Items.AMETHYST_CLUSTER, 1);
        check("block that can't face that way still fits", found == Blocks.AMETHYST_CLUSTER.defaultBlockState(), found);

        // Next to a block of stone, which they have to connect to
        found = swapOne(level, player, Blocks.COBBLESTONE.defaultBlockState(), Items.COBBLESTONE, Items.OAK_FENCE, 1, pos.east());
        check("fences connect", found.getBlock() == Blocks.OAK_FENCE && found.getValue(BlockStateProperties.EAST)
                && !found.getValue(BlockStateProperties.WEST), found);
        found = swapOne(level, player, Blocks.COBBLESTONE.defaultBlockState(), Items.COBBLESTONE, Items.ANDESITE_WALL, 1, pos.east());
        check("walls connect", found.getBlock() == Blocks.ANDESITE_WALL && found.getValue(BlockStateProperties.EAST_WALL) != WallSide.NONE
                && found.getValue(BlockStateProperties.WEST_WALL) == WallSide.NONE, found);

        // Leaves that a player places never decay
        found = swapOne(level, player, Blocks.COBBLESTONE.defaultBlockState(), Items.COBBLESTONE, Items.OAK_LEAVES, 1);
        check("leaves don't decay", found.getBlock() == Blocks.OAK_LEAVES && found.getValue(BlockStateProperties.PERSISTENT), found);

        // Sea pickles and coral are normally in water, but the wand must not bring any along
        found = swapOne(level, player, Blocks.COBBLESTONE.defaultBlockState(), Items.COBBLESTONE, Items.SEA_PICKLE, 1);
        check("sea pickle on land brings no water", found.getBlock() == Blocks.SEA_PICKLE && found.getFluidState().isEmpty(), found);
        found = swapOne(level, player, Blocks.SEAGRASS.defaultBlockState(), Items.SEAGRASS, Items.COBBLESTONE_SLAB, 1);
        check("water around seagrass stays", found.getBlock() == Blocks.COBBLESTONE_SLAB
                && found.getValue(BlockStateProperties.WATERLOGGED), found);

        // On the side of a block of stone. Hanging signs are turned a quarter from the rest
        String[][] onWall = {{"wall_torch", "soul_wall_torch"}, {"oak_wall_sign", "spruce_wall_sign"}, {"white_wall_banner", "red_wall_banner"},
                {"skeleton_wall_skull", "zombie_wall_head"}, {"oak_wall_hanging_sign", "spruce_wall_hanging_sign"}};
        for (String[] pair : onWall) {
            Block from = block(pair[0]), to = block(pair[1]);
            BlockState hanging = from.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                    pair[0].contains("hanging") ? Direction.NORTH : Direction.EAST);
            found = swapOne(level, player, hanging, from.asItem(), to.asItem(), 1, pos.west());
            check("stays on the wall: " + pair[0], found == to.withPropertiesOf(hanging) && owned(player, from.asItem()) == 1
                    && owned(player, to.asItem()) == 0, found);
        }

        // A torch can't float: air below pos
        level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(pos, Blocks.COBBLESTONE.defaultBlockState(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, wand(Items.COBBLESTONE, Items.TORCH));
        player.getInventory().setItem(10, new ItemStack(Items.TORCH));
        InteractionResult result = cast(level, player, InteractionHand.MAIN_HAND);
        check("block that can't stay there isn't placed", result == InteractionResult.FAIL
                && level.getBlockState(pos).getBlock() == Blocks.COBBLESTONE && owned(player, Items.TORCH) == 1, level.getBlockState(pos));
    }

    /** New blocks aren't pressed or lit because of the old one, unless they're the same kind of block. */
    private static void testSwitchedOn(ServerLevel level, ServerPlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        BlockState found = swapOne(level, player, lever.setValue(BlockStateProperties.POWERED, true), Items.LEVER, Items.STONE_BUTTON, 1);
        check("button isn't pressed like the lever", found.getBlock() == Blocks.STONE_BUTTON && !found.getValue(BlockStateProperties.POWERED)
                && found.getValue(BlockStateProperties.ATTACH_FACE) == AttachFace.FLOOR, found);
        found = swapOne(level, player, Blocks.STONE_PRESSURE_PLATE.defaultBlockState().setValue(BlockStateProperties.POWERED, true),
                Items.STONE_PRESSURE_PLATE, Items.OAK_PRESSURE_PLATE, 1);
        check("pressure plate isn't pressed", found == Blocks.OAK_PRESSURE_PLATE.defaultBlockState(), found);
        found = swapOne(level, player, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState().setValue(BlockStateProperties.POWER, 3),
                Items.LIGHT_WEIGHTED_PRESSURE_PLATE, Items.HEAVY_WEIGHTED_PRESSURE_PLATE, 1);
        check("weighted pressure plate isn't pressed", found == Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.defaultBlockState(), found);

        BlockState campfire = Blocks.CAMPFIRE.defaultBlockState();
        found = swapOne(level, player, campfire, Items.CAMPFIRE, Items.FURNACE, 1);
        check("furnace doesn't burn like the campfire", found.getBlock() == Blocks.FURNACE && !found.getValue(BlockStateProperties.LIT), found);
        found = swapOne(level, player, Blocks.FURNACE.defaultBlockState(), Items.FURNACE, Items.CAMPFIRE, 1);
        check("campfire burns", found.getBlock() == Blocks.CAMPFIRE && found.getValue(BlockStateProperties.LIT), found);
        found = swapOne(level, player, Blocks.SEAGRASS.defaultBlockState(), Items.SEAGRASS, Items.CAMPFIRE, 1);
        check("campfire doesn't burn in water", found.getBlock() == Blocks.CAMPFIRE && found.getValue(BlockStateProperties.WATERLOGGED)
                && !found.getValue(BlockStateProperties.LIT), found);
        found = swapOne(level, player, campfire.setValue(BlockStateProperties.LIT, false), Items.CAMPFIRE, Items.SOUL_CAMPFIRE, 1);
        check("campfire that's out stays out", found.getBlock() == Blocks.SOUL_CAMPFIRE && !found.getValue(BlockStateProperties.LIT), found);
        BlockState candle = Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true);
        Block white = block("white_candle");
        found = swapOne(level, player, candle, Items.CANDLE, white.asItem(), 1);
        check("lit candle stays lit", found == white.withPropertiesOf(candle), found);

        // Next to a block of redstone, which has to turn them on like when they're placed by hand
        found = swapPowered(level, player, Items.REDSTONE_LAMP);
        check("lamp next to power is lit", found.getBlock() == Blocks.REDSTONE_LAMP && found.getValue(BlockStateProperties.LIT), found);
        found = swapPowered(level, player, Items.IRON_TRAPDOOR);
        check("trapdoor next to power is open", found.getBlock() == Blocks.IRON_TRAPDOOR && found.getValue(BlockStateProperties.OPEN), found);
        found = swapPowered(level, player, Items.OAK_FENCE_GATE);
        check("fence gate next to power is open", found.getBlock() == Blocks.OAK_FENCE_GATE && found.getValue(BlockStateProperties.OPEN), found);
        // These two turn on a moment later
        for (Block diode : new Block[]{Blocks.REPEATER, Blocks.COMPARATOR}) {
            found = swapPowered(level, player, diode.asItem());
            check("turns on next to power: " + diode, found.getBlock() == diode && level.getBlockTicks().hasScheduledTick(TOP.above(), diode), found);
        }
        found = swapOne(level, player, Blocks.COBBLESTONE.defaultBlockState(), Items.COBBLESTONE, Items.REDSTONE_LAMP, 1);
        check("lamp without power is dark", found == Blocks.REDSTONE_LAMP.defaultBlockState(), found);
    }

    /** Replaces a block that has a block of redstone north of it, which is where repeaters get their power by default. */
    private static BlockState swapPowered(ServerLevel level, ServerPlayer player, Item with) {
        buildStone(level);
        level.setBlock(TOP.above().north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 2);
        level.setBlock(TOP.above(), Blocks.COBBLESTONE.defaultBlockState(), 2);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, wand(Items.COBBLESTONE, with));
        player.getInventory().setItem(10, new ItemStack(with));
        cast(level, player, InteractionHand.MAIN_HAND);
        return level.getBlockState(TOP.above());
    }

    /** Powder snow is the only block that comes in a bucket. */
    private static void testBuckets(ServerLevel level, ServerPlayer player) {
        InteractionHand main = InteractionHand.MAIN_HAND;
        BlockPos pos = TOP.above();
        player.setGameMode(GameType.SURVIVAL);

        BlockState found = swapOne(level, player, Blocks.COBBLESTONE.defaultBlockState(), Items.COBBLESTONE, Items.POWDER_SNOW_BUCKET, 1);
        check("placing powder snow gives the bucket back", found.getBlock() == Blocks.POWDER_SNOW && owned(player, Items.BUCKET) == 1
                && owned(player, Items.POWDER_SNOW_BUCKET) == 0 && owned(player, Items.COBBLESTONE) == 1, found + ", " + owned(player, Items.BUCKET) + " buckets");

        found = swapOne(level, player, Blocks.POWDER_SNOW.defaultBlockState(), Items.POWDER_SNOW_BUCKET, Items.COBBLESTONE, 1);
        check("no free bucket for powder snow", found.getBlock() == Blocks.POWDER_SNOW && owned(player, Items.POWDER_SNOW_BUCKET) == 0
                && owned(player, Items.COBBLESTONE) == 1, found + ", " + owned(player, Items.POWDER_SNOW_BUCKET) + " buckets");

        // Two powder snow, but blocks or buckets for only one of them
        int[][] had = {{2, 1}, {1, 2}};
        for (int[] items : had) {
            buildStone(level);
            level.setBlock(pos, Blocks.POWDER_SNOW.defaultBlockState(), 2);
            level.setBlock(pos.east(), Blocks.POWDER_SNOW.defaultBlockState(), 2);
            player.getInventory().clearContent();
            player.setItemInHand(main, wand(Items.POWDER_SNOW_BUCKET, Items.COBBLESTONE));
            player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, items[0]));
            player.getInventory().setItem(11, new ItemStack(Items.BUCKET, items[1]));
            InteractionResult result = cast(level, player, main);
            boolean first = level.getBlockState(pos).getBlock() == Blocks.COBBLESTONE, second = level.getBlockState(pos.east()).getBlock() == Blocks.COBBLESTONE;
            check("powder snow fills a bucket: " + items[0] + " blocks, " + items[1] + " buckets", result == InteractionResult.FAIL && first != second
                    && owned(player, Items.COBBLESTONE) == items[0] - 1 && owned(player, Items.BUCKET) == items[1] - 1
                    && owned(player, Items.POWDER_SNOW_BUCKET) == 1, result + ", " + owned(player, Items.COBBLESTONE) + " blocks and "
                    + owned(player, Items.BUCKET) + " buckets left");
        }

        player.setGameMode(GameType.CREATIVE);
        found = swapOne(level, player, Blocks.POWDER_SNOW.defaultBlockState(), Items.POWDER_SNOW_BUCKET, Items.COBBLESTONE, 1);
        check("creative needs no bucket", found.getBlock() == Blocks.COBBLESTONE && owned(player, Items.POWDER_SNOW_BUCKET) == 0, found);
        player.setGameMode(GameType.SURVIVAL);
    }

    /** Blocks the wand must not touch, because that would create or destroy something, or because the player can't build there. */
    private static void testLeftAlone(ServerLevel level, ServerPlayer player) {
        InteractionHand main = InteractionHand.MAIN_HAND;
        BlockPos pos = TOP.above();

        buildStone(level);
        BlockState door = Blocks.OAK_DOOR.defaultBlockState();
        level.setBlock(pos, door, 2);
        level.setBlock(pos.above(), door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 2);
        player.getInventory().clearContent();
        player.setItemInHand(main, wand(Items.OAK_DOOR, Items.COBBLESTONE));
        player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 8));
        cast(level, player, main);
        check("doors stay whole", level.getBlockState(pos).getBlock() == Blocks.OAK_DOOR
                && level.getBlockState(pos.above()).getBlock() == Blocks.OAK_DOOR && owned(player, Items.OAK_DOOR) == 0,
                level.getBlockState(pos) + ", " + owned(player, Items.OAK_DOOR) + " doors back");

        buildStone(level);
        Block bed = BuiltInRegistries.BLOCK.stream().filter(b -> b.defaultBlockState().hasProperty(BlockStateProperties.BED_PART)).findFirst().orElseThrow();
        BlockState foot = bed.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        level.setBlock(pos, foot.setValue(BlockStateProperties.BED_PART, BedPart.FOOT), 2);
        level.setBlock(pos.east(), foot.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), 2);
        player.setItemInHand(main, wand(bed.asItem(), Items.COBBLESTONE));
        cast(level, player, main);
        check("beds stay whole", level.getBlockState(pos).getBlock() == bed && level.getBlockState(pos.east()).getBlock() == bed
                && owned(player, bed.asItem()) == 0, level.getBlockState(pos));

        buildStone(level);
        // With a command, because the code for signs is different on newer versions
        MinecraftServer server = level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "setblock " + pos.getX() + " " + pos.getY()
                + " " + pos.getZ() + " minecraft:oak_sign{front_text:{messages:['\"Home\"','\"\"','\"\"','\"\"']}}");
        String before = signData(level, pos);
        player.setItemInHand(main, wand(Items.OAK_SIGN, Items.COBBLESTONE));
        cast(level, player, main);
        check("sign keeps its text", before.contains("Home") && before.equals(signData(level, pos)), before);

        BlockState found = swapOne(level, player, Blocks.CAKE.defaultBlockState().setValue(BlockStateProperties.BITES, 6), Items.CAKE, Items.COBBLESTONE, 1);
        check("no whole cake for an eaten one", found.getBlock() == Blocks.CAKE && owned(player, Items.CAKE) == 0, found);

        BlockState[] filled = {
                Blocks.WATER_CAULDRON.defaultBlockState(),
                Blocks.COMPOSTER.defaultBlockState().setValue(BlockStateProperties.LEVEL_COMPOSTER, 8),
                Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(BlockStateProperties.RESPAWN_ANCHOR_CHARGES, 4),
                Blocks.BEEHIVE.defaultBlockState().setValue(BlockStateProperties.LEVEL_HONEY, 5)
        };
        for (BlockState full : filled) {
            Item item = full.getBlock().asItem();
            found = swapOne(level, player, full, item, Items.COBBLESTONE, 1);
            check("stays when it's filled: " + item, found == full && owned(player, item) == 0, found);
        }

        // One pale moss carpet can grow up a wall and be two blocks. Minecraft 1.20.1 and 1.21.1 don't have it
        Block carpet = block("pale_moss_carpet");
        if (carpet == null) {
            check("no free pale moss carpet", true, "not in this version");
        } else {
            BlockState upper = carpet.defaultBlockState().setValue(BlockStateProperties.BOTTOM, false);
            found = swapOne(level, player, upper, carpet.asItem(), Items.COBBLESTONE, 1);
            check("no free pale moss carpet", found == upper && owned(player, carpet.asItem()) == 0,
                    found + ", " + owned(player, carpet.asItem()) + " back");
        }

        found = swapOne(level, player, Blocks.BARREL.defaultBlockState(), Items.BARREL, Items.COBBLESTONE, 1);
        check("empty barrel is replaced", found.getBlock() == Blocks.COBBLESTONE && owned(player, Items.BARREL) == 1, found);

        buildStone(level);
        level.setBlock(pos, Blocks.SHULKER_BOX.defaultBlockState(), 2);
        ((Container) level.getBlockEntity(pos)).setItem(0, new ItemStack(Items.DIAMOND, 3));
        player.getInventory().clearContent();
        player.setItemInHand(main, wand(Items.SHULKER_BOX, Items.COBBLESTONE));
        player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 8));
        cast(level, player, main);
        check("filled shulker box keeps its items", level.getBlockEntity(pos) instanceof Container box
                && box.getItem(0).getCount() == 3, level.getBlockState(pos));

        buildStone(level);
        player.setGameMode(GameType.ADVENTURE);
        player.setItemInHand(main, wand(Items.STONE, Items.COBBLESTONE));
        player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 64));
        InteractionResult result = cast(level, player, main);
        check("no casting in adventure mode", result == InteractionResult.FAIL
                && blocks(level, true).get(Blocks.STONE) == IN_RANGE, result);

        // The game has one rule for the world border and spawn protection. The border is the one that's easy to move
        player.setGameMode(GameType.CREATIVE);
        double size = level.getWorldBorder().getSize();
        level.getWorldBorder().setSize(5);
        cast(level, player, main);
        level.getWorldBorder().setSize(size);
        int changed = blocks(level, true).getOrDefault(Blocks.COBBLESTONE, 0);
        boolean outside = level.getBlockState(TOP.offset(4, 0, 0)).getBlock() == Blocks.COBBLESTONE;
        check("nothing changes where players can't build", changed > 0 && !outside, changed + " replaced");
        player.setItemInHand(main, ItemStack.EMPTY);
    }

    /** Blocks that were used remember that, but the wand replaces them when there's nothing in them any more. */
    private static void testEmptied(ServerLevel level, ServerPlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = TOP.above();

        castAtUsed(level, player, "hopper", Blocks.HOPPER, true, () -> tick(level, pos, 5));
        castAtUsed(level, player, "hopper with an item", Blocks.HOPPER, false, () -> {
            tick(level, pos, 5);
            container(level, pos).setItem(0, new ItemStack(Items.DIAMOND));
        });

        // A stick doesn't burn long enough to smelt it, so there's no experience in the furnace either
        castAtUsed(level, player, "furnace that has burned out", Blocks.FURNACE, true, () -> {
            container(level, pos).setItem(0, new ItemStack(Items.RAW_IRON));
            container(level, pos).setItem(1, new ItemStack(Items.STICK));
            tick(level, pos, 400);
            container(level, pos).setItem(0, ItemStack.EMPTY);
        });
        castAtUsed(level, player, "furnace that still burns", Blocks.FURNACE, false, () -> {
            container(level, pos).setItem(0, new ItemStack(Items.RAW_IRON));
            container(level, pos).setItem(1, new ItemStack(Items.COAL));
            tick(level, pos, 20);
            container(level, pos).setItem(0, ItemStack.EMPTY);
        });
        castAtUsed(level, player, "furnace with experience", Blocks.FURNACE, false, () -> {
            container(level, pos).setItem(0, new ItemStack(Items.RAW_IRON));
            for (int stick = 0; stick < 2; stick++) {
                container(level, pos).setItem(1, new ItemStack(Items.STICK));
                tick(level, pos, 100);
            }
            tick(level, pos, 10);
            container(level, pos).setItem(2, ItemStack.EMPTY);
        });

        castAtUsed(level, player, "brewing stand", Blocks.BREWING_STAND, true, () -> data(level, pos, "{total_brew_time:400,total_fuel:20}"));
        castAtUsed(level, player, "brewing stand with fuel", Blocks.BREWING_STAND, false, () -> data(level, pos, "{Fuel:5b}"));
        castAtUsed(level, player, "campfire", Blocks.CAMPFIRE, true, () -> data(level, pos, "{CookingTimes:[I;600,0,0,0],CookingTotalTimes:[I;600,0,0,0]}"));
        castAtUsed(level, player, "comparator", Blocks.COMPARATOR, true, () -> data(level, pos, "{OutputSignal:7}"));
        castAtUsed(level, player, "chiseled bookshelf", Blocks.CHISELED_BOOKSHELF, true, () -> {
            container(level, pos).setItem(2, new ItemStack(Items.BOOK));
            container(level, pos).removeItem(2, 1);
        });
        castAtUsed(level, player, "chiseled bookshelf with a book", Blocks.CHISELED_BOOKSHELF, false,
                () -> container(level, pos).setItem(2, new ItemStack(Items.BOOK)));
        castAtUsed(level, player, "jukebox", Blocks.JUKEBOX, true, () -> {
            container(level, pos).setItem(0, new ItemStack(Items.MUSIC_DISC_13));
            tick(level, pos, 50);
            container(level, pos).removeItem(0, 1);
        });
    }

    private static void castAtUsed(ServerLevel level, ServerPlayer player, String what, Block block, boolean empty, Runnable use) {
        BlockPos pos = TOP.above();
        buildStone(level);
        level.setBlock(pos, block.defaultBlockState(), 2);
        use.run();
        BlockState used = level.getBlockState(pos);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, wand(block.asItem(), Items.COBBLESTONE));
        player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE));
        cast(level, player, InteractionHand.MAIN_HAND);
        BlockState found = level.getBlockState(pos);
        check((empty ? "replaces a used but empty " : "leaves alone a ") + what, used.getBlock() == block
                && found == (empty ? Blocks.COBBLESTONE.defaultBlockState() : used) && owned(player, block.asItem()) == (empty ? 1 : 0), found);
    }

    private static Container container(ServerLevel level, BlockPos pos) {
        return (Container) level.getBlockEntity(pos);
    }

    /** Lets the block at this spot do what it does every tick. */
    @SuppressWarnings("unchecked")
    private static void tick(ServerLevel level, BlockPos pos, int times) {
        for (int i = 0; i < times; i++) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            BlockState state = level.getBlockState(pos);
            BlockEntityTicker<BlockEntity> ticker = state.getTicker(level, (BlockEntityType<BlockEntity>) blockEntity.getType());
            if (ticker != null) ticker.tick(level, pos, state, blockEntity);
        }
    }

    private static void data(ServerLevel level, BlockPos pos, String data) {
        MinecraftServer server = level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                "data merge block " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + data);
    }

    /** Claim and colony mods can refuse a block, like when the player breaks or places it by hand. */
    private static void testProtection(ServerLevel level, ServerPlayer player) throws Exception {
        Class.forName("tech.jarno.wandofvariance.item.StandInClaims").getMethod("register").invoke(null);
        InteractionHand main = InteractionHand.MAIN_HAND;
        BlockPos pos = TOP.above();
        player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(main, wand(Items.STONE, Items.COBBLESTONE));

        InteractionResult result = castWithClaims(level, player, any -> true, any -> true);
        check("asks other mods about every block", result == InteractionResult.SUCCESS && breaksAsked == IN_RANGE
                && placesAsked == (asksToPlace ? IN_RANGE : 0) && askedRight, breaksAsked + " to break, " + placesAsked + " to place");
        check("replaces everything when they allow it", blocks(level, true).equals(Map.of(Blocks.COBBLESTONE, IN_RANGE)), blocks(level, true));

        result = castWithClaims(level, player, any -> false, any -> true);
        check("changes nothing when the block it's aimed at is protected", result == InteractionResult.FAIL
                && blocks(level, true).equals(Map.of(Blocks.STONE, IN_RANGE)), result + ", " + blocks(level, true));
        check("asks only once then", breaksAsked == 1 && placesAsked == 0, breaksAsked);

        // A cast at TOP reaches four chunks. The two in the west are protected
        result = castWithClaims(level, player, at -> at.getX() >= 0, any -> true);
        check("leaves protected chunks alone", result == InteractionResult.SUCCESS && onlyEastReplaced(level), blocks(level, true));
        check("asks once for every protected chunk", refusals == 2, refusals);

        // Mods can allow breaking but not placing. The wand must not take or give anything then
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setItemInHand(main, wand(Items.STONE, Items.COBBLESTONE));
        for (int slot = 9; slot < 24; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        Predicate<BlockPos> east = at -> at.getX() >= 0;
        result = castWithClaims(level, player, asksToPlace ? any -> true : east, east);
        int replaced = blocks(level, true).getOrDefault(Blocks.COBBLESTONE, 0);
        check("leaves blocks that can't be placed alone", result == InteractionResult.SUCCESS && refusals == 2 && onlyEastReplaced(level),
                result + ", " + blocks(level, true));
        check("refused blocks cost nothing", replaced == 6 * 11 * 6 && owned(player, Items.COBBLESTONE) == 15 * 64 - replaced
                && owned(player, Items.STONE) == replaced, owned(player, Items.COBBLESTONE) + " left, " + owned(player, Items.STONE) + " back");

        // A torch on the side of the block only falls off when the block is really replaced
        BlockState torch = Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        for (boolean allowed : new boolean[]{false, true}) {
            canBreak = any -> allowed || asksToPlace;
            canPlace = any -> allowed;
            buildStone(level);
            level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 2);
            level.setBlock(pos.east(), torch, 2);
            player.getInventory().clearContent();
            player.setItemInHand(main, wand(Items.BARREL, Items.OAK_FENCE));
            player.getInventory().setItem(10, new ItemStack(Items.OAK_FENCE));
            cast(level, player, main);
            BlockState found = level.getBlockState(pos), beside = level.getBlockState(pos.east());
            if (allowed) {
                check("blocks around it notice the new one", found.getBlock() == Blocks.OAK_FENCE && level.getBlockEntity(pos) == null
                        && beside.isAir() && owned(player, Items.BARREL) == 1, found + " next to " + beside);
            } else {
                check("a refused block is as it was", found == Blocks.BARREL.defaultBlockState() && level.getBlockEntity(pos) instanceof Container
                        && beside == torch && owned(player, Items.OAK_FENCE) == 1 && owned(player, Items.BARREL) == 0, found + " next to " + beside);
            }
        }

        // Some mods break the block themselves when they're asked, like the ones that mine a whole vein
        canBreak = at -> level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        BlockState found = swapOne(level, player, Blocks.COBBLESTONE.defaultBlockState(), Items.COBBLESTONE, Items.ANDESITE, 1);
        check("no free block when another mod breaks it", found.isAir() && owned(player, Items.ANDESITE) == 1
                && owned(player, Items.COBBLESTONE) == 0, found + ", " + owned(player, Items.COBBLESTONE) + " back");

        canBreak = canPlace = any -> true;
        player.setItemInHand(main, ItemStack.EMPTY);
    }

    private static InteractionResult castWithClaims(ServerLevel level, ServerPlayer player, Predicate<BlockPos> breaking, Predicate<BlockPos> placing) {
        buildStone(level);
        canBreak = breaking;
        canPlace = placing;
        breaksAsked = placesAsked = refusals = 0;
        askedRight = true;
        return cast(level, player, InteractionHand.MAIN_HAND);
    }

    /** Whether everything in range is replaced, except in the chunks in the west. */
    private static boolean onlyEastReplaced(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(TOP.offset(-5, -5, -5), TOP.offset(5, 0, 5))) {
            if (level.getBlockState(pos).getBlock() != (pos.getX() < 0 ? Blocks.STONE : Blocks.COBBLESTONE)) return false;
        }
        return true;
    }

    private static String signData(ServerLevel level, BlockPos pos) {
        BlockEntity sign = level.getBlockEntity(pos);
        return sign == null ? "no sign" : BlockEntityCompat.save(sign, level).toString();
    }

    /** Casts at a single block on top of the stone, with that many of the new block in the inventory and stone at the given spots. Returns what's there after it. */
    private static BlockState swapOne(ServerLevel level, ServerPlayer player, BlockState old, Item replace, Item with, int count, BlockPos... stone) {
        buildStone(level);
        for (BlockPos pos : stone) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
        }
        level.setBlock(TOP.above(), old, 2);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, wand(replace, with));
        player.getInventory().setItem(10, new ItemStack(with, count));
        cast(level, player, InteractionHand.MAIN_HAND);
        return level.getBlockState(TOP.above());
    }

    /** Slot 0 is the block to replace, 1 to 5 are the mix, and the player's own inventory starts at 6. */
    private static void testMenu(ServerPlayer player, InteractionHand hand) throws Exception {
        String in = hand == InteractionHand.MAIN_HAND ? " (main hand)" : " (off hand)";
        player.getInventory().clearContent();
        player.setItemInHand(hand, newWand());
        WandOfVarianceMenu menu = new WandOfVarianceMenu(null, 1, player.getInventory(), hand);
        check("menu opens" + in, menu.slots.size() == 42 && menu.stillValid(player), menu.slots.size() + " slots");

        menu.setCarried(new ItemStack(Items.STONE, 5));
        click(menu, 0, PICKUP, player);
        check("click copies the held block" + in, holds(menu, 0, Items.STONE) && menu.getSlot(0).getItem().getCount() == 1
                && menu.getCarried().getCount() == 5, menu.getSlot(0).getItem() + ", holding " + menu.getCarried());
        menu.setCarried(new ItemStack(Items.STICK));
        click(menu, 0, PICKUP, player);
        check("click ignores a stick" + in, holds(menu, 0, Items.STONE), menu.getSlot(0).getItem());

        menu.setCarried(ItemStack.EMPTY);
        player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 3));
        player.getInventory().setItem(10, new ItemStack(Items.STICK, 3));
        click(menu, 6, QUICK_MOVE, player);
        click(menu, 6, QUICK_MOVE, player);
        click(menu, 7, QUICK_MOVE, player);
        check("shift-click adds blocks to the mix" + in, holds(menu, 1, Items.COBBLESTONE) && holds(menu, 2, Items.COBBLESTONE)
                && !menu.getSlot(3).hasItem() && player.getInventory().getItem(9).getCount() == 3,
                menu.getSlot(1).getItem() + ", " + menu.getSlot(2).getItem() + ", " + menu.getSlot(3).getItem());

        menu.setCarried(new ItemStack(Items.COBBLESTONE));
        click(menu, 20, PICKUP_ALL, player);
        check("double-click gives no free blocks" + in, menu.getCarried().getCount() == 4 && menu.getSlot(1).hasItem(), menu.getCarried());

        menu.setCarried(ItemStack.EMPTY);
        click(menu, 1, PICKUP, player);
        check("empty hand clears a slot" + in, !menu.getSlot(1).hasItem() && menu.getSlot(2).hasItem(), menu.getSlot(1).getItem());

        WandOfVarianceMenu reopened = new WandOfVarianceMenu(null, 2, player.getInventory(), hand);
        check("wand remembers its mix" + in, holds(reopened, 0, Items.STONE) && !reopened.getSlot(1).hasItem()
                && holds(reopened, 2, Items.COBBLESTONE), reopened.getSlot(0).getItem() + ", " + reopened.getSlot(2).getItem());
        click(reopened, 0, PICKUP, player);
        click(reopened, 2, PICKUP, player);
        check("cleared wand is like a new one" + in, ItemStack.matches(player.getItemInHand(hand), newWand()), player.getItemInHand(hand));

        player.setItemInHand(hand, ItemStack.EMPTY);
        check("menu closes when the wand is gone" + in, !menu.stillValid(player), "");
    }

    /** With a real client (servertest.py --client): casts at a wall and opens the menu, with pauses for the screenshots. */
    private static void testClient(MinecraftServer server) throws Exception {
        while (server.getPlayerList().getPlayers().isEmpty()) {
            Thread.sleep(500);
        }
        Thread.sleep(6000);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        server.execute(() -> {
            ServerLevel level = server.overworld();
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-14, 196, -4), new BlockPos(14, 214, 14))) {
                Block block = pos.getY() <= 199 ? Blocks.SMOOTH_STONE : pos.getZ() == 10 && pos.getY() < 212 ? Blocks.STONE_BRICKS : Blocks.AIR;
                level.setBlock(pos, block.defaultBlockState(), 2);
            }
            player.setGameMode(GameType.CREATIVE);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, wand(Items.STONE_BRICKS, Items.MOSSY_STONE_BRICKS,
                    Items.CRACKED_STONE_BRICKS, Items.COBBLESTONE, Items.ANDESITE, Items.STONE_BRICKS));
            player.getInventory().setItem(9, new ItemStack(Items.MOSSY_COBBLESTONE, 12));
            player.connection.teleport(0.5, 200, -1.5, 0, -14);
        });
        Thread.sleep(5000);
        screenshot("wall-before");
        server.execute(() -> ModMenus.open(player, InteractionHand.MAIN_HAND));
        Thread.sleep(3000);
        String shown = ClientSide.openMenu();
        screenshot("menu");
        check("client shows the wand's blocks in the menu", shown.equals("WandOfVarianceMenu stone_bricks mossy_stone_bricks"
                + " cracked_stone_bricks cobblestone andesite stone_bricks"), shown);
        // servertest.py points at the wand for this one
        screenshot("tooltip");
        server.execute(player::closeContainer);
        Thread.sleep(1000);
        server.execute(() -> System.out.println("[SELFTEST] client cast: " + cast(server.overworld(), player, InteractionHand.MAIN_HAND)));
        Thread.sleep(3000);
        screenshot("wall-after");

        server.execute(() -> {
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, wand(Items.STONE_BRICKS, Items.ANDESITE));
            player.getInventory().setItem(9, new ItemStack(Items.ANDESITE));
            cast(server.overworld(), player, InteractionHand.MAIN_HAND);
        });
        Thread.sleep(1000);
        shown = ClientSide.message();
        check("client says which block ran out", shown.equals("Not enough Andesite left"), shown);
        System.out.println("[SELFTEST] CLIENT DONE");
    }

    /** servertest.py takes the screenshot when it reads this line. */
    private static void screenshot(String name) throws InterruptedException {
        System.out.println("[SELFTEST] SCREENSHOT " + name);
        Thread.sleep(4000);
    }

    // ------------------------------------------------------------------------------------------------------ Helpers

    private static ServerPlayer fakePlayer(ServerLevel level) throws Exception {
        String[][] options = {
                {"net.fabricmc.fabric.api.entity.FakePlayer", "get"},
                {"net.minecraftforge.common.util.FakePlayerFactory", "getMinecraft"},
                {"net.neoforged.neoforge.common.util.FakePlayerFactory", "getMinecraft"},
                {"tech.jarno.wandofvariance.item.StandInPlayer", "create"}
        };
        for (String[] option : options) {
            Class<?> type;
            try {
                type = Class.forName(option[0]);
            } catch (ClassNotFoundException e) {
                continue;
            }
            return (ServerPlayer) type.getMethod(option[1], ServerLevel.class).invoke(null, level);
        }
        throw new IllegalStateException("No fake player on this loader");
    }

    private static void lookDown(Player player, boolean down) {
        player.setXRot(down ? 90 : -90);
        player.setYRot(0);
    }

    /** A block of stone with TOP in the middle of its top layer, wider than a cast. The 16 keeps half doors from dropping items. */
    private static void buildStone(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(TOP.offset(-8, -8, -8), TOP.offset(8, 8, 8))) {
            level.setBlock(pos, (pos.getY() <= TOP.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2 | 16);
        }
    }

    /** Counts what the block of stone is made of now, either in range of the cast or around it. */
    private static Map<Block, Integer> blocks(ServerLevel level, boolean inRange) {
        Map<Block, Integer> counts = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(TOP.offset(-8, -8, -8), TOP.offset(8, 0, 8))) {
            boolean near = Math.abs(pos.getX()) <= 5 && Math.abs(pos.getZ()) <= 5 && TOP.getY() - pos.getY() <= 5;
            if (near == inRange) {
                counts.merge(level.getBlockState(pos).getBlock(), 1, Integer::sum);
            }
        }
        return counts;
    }

    /** Null if this version doesn't have it. Not every block has the same field in Blocks on every version. */
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.stream()
                .filter(block -> BuiltInRegistries.BLOCK.getKey(block).toString().equals("minecraft:" + name)).findFirst().orElse(null);
    }

    private static ItemStack newWand() {
        return new ItemStack(ModItems.wandOfVariance.asItem());
    }

    private static ItemStack wand(Item replace, Item... mix) {
        ItemStack wand = newWand();
        SimpleContainer container = new SimpleContainer(42);
        container.setItem(36, new ItemStack(replace));
        for (int i = 0; i < mix.length; i++) {
            container.setItem(37 + i, new ItemStack(mix[i]));
        }
        WandContents.save(wand, container);
        return wand;
    }

    private static InteractionResult cast(ServerLevel level, ServerPlayer player, InteractionHand hand) {
        return ((WandItem) player.getItemInHand(hand).getItem()).useWand(level, player, hand);
    }

    private static int owned(Player player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() == item) count += stack.getCount();
        }
        return count;
    }

    private static boolean holds(WandOfVarianceMenu menu, int slot, Item item) {
        return menu.getSlot(slot).getItem().getItem() == item;
    }

    /** The enum for the kind of click has another name on newer versions, but the same order. */
    private static void click(WandOfVarianceMenu menu, int slot, int kind, Player player) throws Exception {
        for (Method method : WandOfVarianceMenu.class.getDeclaredMethods()) {
            Class<?>[] types = method.getParameterTypes();
            if (types.length == 4 && types[0] == int.class && types[2].isEnum()) {
                method.invoke(menu, slot, 0, types[2].getEnumConstants()[kind], player);
                return;
            }
        }
        throw new IllegalStateException("The menu has no clicked method");
    }

    /** Its own class, because dedicated servers don't have Minecraft's client classes. */
    private static final class ClientSide {

        /** What the player really sees: the menu on the client, not the one on the server. */
        static String openMenu() {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.submit(() -> {
                AbstractContainerMenu menu = minecraft.player.containerMenu;
                StringBuilder shown = new StringBuilder(menu.getClass().getSimpleName());
                for (int slot = 0; slot < 6; slot++) {
                    shown.append(' ').append(BuiltInRegistries.ITEM.getKey(menu.getSlot(slot).getItem().getItem()).getPath());
                }
                return shown.toString();
            }).join();
        }

        /** The text above the hotbar. Minecraft keeps it in a private field, and in another class on newer versions. */
        static String message() {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.submit(() -> {
                try {
                    List<String> texts = new ArrayList<>();
                    findTexts(minecraft.gui, 2, texts);
                    return texts.stream().filter(text -> text.contains("Andesite") && !text.equals("Andesite")).findFirst().orElse("nothing in " + texts);
                } catch (IllegalAccessException e) {
                    return e.toString();
                }
            }).join();
        }

        private static void findTexts(Object in, int depth, List<String> texts) throws IllegalAccessException {
            // Forge has its own class on top of Minecraft's
            for (Class<?> type = in.getClass(); type != Object.class; type = type.getSuperclass()) {
                if (!type.getName().startsWith("net.minecraft.")) continue;
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) continue;
                    field.setAccessible(true);
                    Object value = field.get(in);
                    if (value instanceof Component text) {
                        texts.add(text.getString());
                    } else if (value != null && depth > 0 && value.getClass().getName().startsWith("net.minecraft.client.gui.")) {
                        findTexts(value, depth - 1, texts);
                    }
                }
            }
        }
    }

    private interface Task {
        void run() throws Exception;
    }

    private static void background(Task task) {
        Thread thread = new Thread(() -> {
            try {
                task.run();
            } catch (Throwable t) {
                System.out.println("[SELFTEST] FAIL " + t);
                t.printStackTrace(System.out);
            }
        }, "selftest");
        thread.setDaemon(true);
        thread.start();
    }
}
