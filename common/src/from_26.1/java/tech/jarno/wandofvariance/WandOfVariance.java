package tech.jarno.wandofvariance;

import net.blay09.mods.balm.Balm;
import net.blay09.mods.balm.platform.config.BalmConfig;
import net.blay09.mods.balm.platform.module.BalmModule;
import net.blay09.mods.balm.world.inventory.BalmMenuTypeRegistrar;
import net.blay09.mods.balm.world.item.BalmItemRegistrar;
import net.minecraft.resources.Identifier;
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

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static WandOfVarianceConfig config() {
        return Balm.config().getActiveConfig(WandOfVarianceConfig.class);
    }

    public static BlockProtection blockProtection() {
        return blockProtection;
    }

    @Override
    public Identifier getId() {
        return id("common");
    }

    @Override
    public void registerConfig(BalmConfig config) {
        config.registerConfig(WandOfVarianceConfig.class);
    }

    @Override
    public void registerItems(BalmItemRegistrar items) {
        ModItems.initialize(items);
    }

    @Override
    public void registerMenuTypes(BalmMenuTypeRegistrar menuTypes) {
        ModMenus.initialize(menuTypes);
    }
}
