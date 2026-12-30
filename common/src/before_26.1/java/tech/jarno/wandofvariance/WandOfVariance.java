package tech.jarno.wandofvariance;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.config.BalmConfig;
import net.blay09.mods.balm.api.item.BalmItems;
import net.blay09.mods.balm.api.menu.BalmMenus;
import net.blay09.mods.balm.api.module.BalmModule;
import net.minecraft.resources.ResourceLocation;
import tech.jarno.wandofvariance.item.BlockProtection;
import tech.jarno.wandofvariance.item.ModItems;
import tech.jarno.wandofvariance.menu.ModMenus;

/** Loader independent entry point. Every loader hands this module to Balm, which registers everything at the right time. */
public class WandOfVariance implements BalmModule {

    public static final String MOD_ID = "wandofvariance";

    private static BlockProtection blockProtection;

    public WandOfVariance(BlockProtection blockProtection) {
        WandOfVariance.blockProtection = blockProtection;
    }

    public static ResourceLocation id(String path) {
        // The constructor went private in 1.21 and fromNamespaceAndPath doesn't exist before that, this works on both
        return ResourceLocation.tryBuild(MOD_ID, path);
    }

    public static WandOfVarianceConfig config() {
        return Balm.getConfig().getActiveConfig(WandOfVarianceConfig.class);
    }

    public static BlockProtection blockProtection() {
        return blockProtection;
    }

    @Override
    public ResourceLocation getId() {
        return id("common");
    }

    @Override
    public void registerConfig(BalmConfig config) {
        config.registerConfig(WandOfVarianceConfig.class);
    }

    @Override
    public void registerItems(BalmItems items) {
        ModItems.initialize(items);
    }

    @Override
    public void registerMenus(BalmMenus menus) {
        ModMenus.initialize(menus);
    }
}
