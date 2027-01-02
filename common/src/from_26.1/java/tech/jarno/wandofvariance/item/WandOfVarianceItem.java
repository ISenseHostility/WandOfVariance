package tech.jarno.wandofvariance.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class WandOfVarianceItem extends WandItem {

    public WandOfVarianceItem(Properties properties) {
        // Minecraft has its own list of the blocks, like for shulker boxes, but that one doesn't say what they're for
        super(properties.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true)));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return useWand(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        tooltip(stack).forEach(lines);
    }
}
