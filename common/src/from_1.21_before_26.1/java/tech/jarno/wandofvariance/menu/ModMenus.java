package tech.jarno.wandofvariance.menu;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.DeferredObject;
import net.blay09.mods.balm.api.menu.BalmMenuFactory;
import net.blay09.mods.balm.api.menu.BalmMenuProvider;
import net.blay09.mods.balm.api.menu.BalmMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import static tech.jarno.wandofvariance.WandOfVariance.id;

public class ModMenus {

    /** The client needs no extra data to open the menu. */
    private static final StreamCodec<RegistryFriendlyByteBuf, Unit> NO_DATA = StreamCodec.unit(Unit.INSTANCE);

    public static DeferredObject<MenuType<WandOfVarianceMenu>> wandOfVarianceMenu;

    public static void initialize(BalmMenus menus) {
        wandOfVarianceMenu = menus.registerMenu(id("wandofvariance"), new BalmMenuFactory<WandOfVarianceMenu, Unit>() {
            @Override
            public WandOfVarianceMenu create(int containerId, Inventory inventory, Unit data) {
                return new WandOfVarianceMenu(wandOfVarianceMenu.get(), containerId, inventory);
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, Unit> getStreamCodec() {
                return NO_DATA;
            }
        });
    }

    /** Opens the menu of the wand in the given hand. Only call this on the server. */
    public static void open(Player player, InteractionHand hand) {
        Balm.getNetworking().openMenu(player, new BalmMenuProvider<Unit>() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("item.wandofvariance.wand_of_variance");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                return new WandOfVarianceMenu(wandOfVarianceMenu.get(), containerId, inventory, hand);
            }

            @Override
            public Unit getScreenOpeningData(ServerPlayer player) {
                return Unit.INSTANCE;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, Unit> getScreenStreamCodec() {
                return NO_DATA;
            }
        });
    }
}
