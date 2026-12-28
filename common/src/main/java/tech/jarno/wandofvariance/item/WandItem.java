package tech.jarno.wandofvariance.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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

    protected static Component tooltip() {
        return Component.translatable("tooltip.wandofvariance.press").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(" Shift + RMB ").withStyle(ChatFormatting.YELLOW))
                .append(Component.translatable("tooltip.wandofvariance.access_menu").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
