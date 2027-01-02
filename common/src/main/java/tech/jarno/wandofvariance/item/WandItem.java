package tech.jarno.wandofvariance.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.WandOfVarianceConfig;
import tech.jarno.wandofvariance.menu.ModMenus;
import tech.jarno.wandofvariance.menu.WandMenu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The parts of the wand that are the same on every Minecraft version. */
public abstract class WandItem extends Item {

    protected WandItem(Properties properties) {
        super(properties
                .stacksTo(1)
                .fireResistant()
                .rarity(Rarity.RARE)
        );
    }

    /** Sneaking opens the wand's menu, anything else casts it. */
    protected InteractionResult useWand(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            ModMenus.open(player, hand);
            return InteractionResult.SUCCESS;
        }
        WandOfVarianceConfig config = WandOfVariance.config();
        return BlockMixer.cast(level, player, player.getItemInHand(hand), config.wandRange, config.wandRadius);
    }

    /** How to open the menu, and which blocks the wand is set to. */
    protected static List<Component> tooltip(ItemStack wand) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.wandofvariance.press").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(" Shift + RMB ").withStyle(ChatFormatting.YELLOW))
                .append(Component.translatable("tooltip.wandofvariance.access_menu").withStyle(ChatFormatting.GRAY)));

        Container contents = WandContents.load(wand);
        ItemStack toReplace = contents.getItem(WandMenu.REPLACE_SLOT);
        if (!toReplace.isEmpty()) {
            lines.add(Component.translatable("tooltip.wandofvariance.replaces", toReplace.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        Map<Item, Integer> mix = new LinkedHashMap<>();
        BlockMixer.mix(contents).forEach(block -> mix.merge(block, 1, Integer::sum));
        if (!mix.isEmpty()) {
            lines.add(Component.translatable("tooltip.wandofvariance.mix").withStyle(ChatFormatting.GRAY));
            mix.forEach((block, slots) -> {
                Component name = new ItemStack(block).getHoverName();
                lines.add((slots == 1 ? Component.translatable("tooltip.wandofvariance.mix_block", name)
                        : Component.translatable("tooltip.wandofvariance.mix_blocks", name, slots)).withStyle(ChatFormatting.GRAY));
            });
        }
        return lines;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
