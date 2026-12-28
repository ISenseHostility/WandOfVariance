package tech.jarno.wandofvariance.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Player methods that Minecraft renamed or changed between versions. */
public final class PlayerCompat {

    private PlayerCompat() {
    }

    public static void showAboveHotbar(Player player, Component message) {
        player.sendOverlayMessage(message);
    }

    public static void giveOrDrop(Player player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
    }
}
