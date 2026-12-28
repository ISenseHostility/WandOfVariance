package tech.jarno.wandofvariance.menu;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.DeferredObject;
import net.blay09.mods.balm.api.menu.BalmMenuProvider;
import net.blay09.mods.balm.api.menu.BalmMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import static tech.jarno.wandofvariance.WandOfVariance.id;

public class ModMenus {

    public static DeferredObject<MenuType<WandOfVarianceMenu>> wandOfVarianceMenu;

    public static void initialize(BalmMenus menus) {
        wandOfVarianceMenu = menus.registerMenu(id("wandofvariance"),
                (containerId, inventory, data) -> new WandOfVarianceMenu(wandOfVarianceMenu.get(), containerId, inventory));
    }

    /** Opens the menu of the wand in the given hand. Only call this on the server. */
    public static void open(Player player, InteractionHand hand) {
        Balm.getNetworking().openMenu(player, new BalmMenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("item.wandofvariance.wand_of_variance");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                return new WandOfVarianceMenu(wandOfVarianceMenu.get(), containerId, inventory, hand);
            }
        });
    }
}
