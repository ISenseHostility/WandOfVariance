package tech.jarno.wandofvariance.client;

import net.blay09.mods.balm.client.gui.screens.inventory.BalmMenuScreenRegistrar;
import net.blay09.mods.balm.client.platform.module.BalmClientModule;
import net.minecraft.resources.Identifier;
import tech.jarno.wandofvariance.client.gui.screen.WandOfVarianceScreen;
import tech.jarno.wandofvariance.menu.ModMenus;

import static tech.jarno.wandofvariance.WandOfVariance.id;

public class WandOfVarianceClient implements BalmClientModule {

    @Override
    public Identifier getId() {
        return id("client");
    }

    @Override
    public void registerMenuScreens(BalmMenuScreenRegistrar screens) {
        screens.register(ModMenus.wandOfVarianceMenu, WandOfVarianceScreen::new);
    }
}
