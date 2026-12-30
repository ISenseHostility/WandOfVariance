package tech.jarno.wandofvariance.forge;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.forge.ForgeLoadContext;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.forge.client.ForgeWandOfVarianceClient;
import tech.jarno.wandofvariance.item.ModItems;

@Mod(WandOfVariance.MOD_ID)
public class ForgeWandOfVariance {

    // No-arg constructor on purpose: Forge only learned to pass FMLJavaModLoadingContext to the constructor in 47.4,
    // and NeoForge for 1.20.1 (47.1.x) never did. That makes get() the only call that works on every 1.20.1 loader,
    // even though newer Forge marks it deprecated.
    @SuppressWarnings("removal")
    public ForgeWandOfVariance() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeLoadContext context = new ForgeLoadContext(modEventBus);

        Balm.initializeMod(WandOfVariance.MOD_ID, context, new WandOfVariance(new ForgeBlockProtection()));
        if (FMLEnvironment.dist.isClient()) {
            ForgeWandOfVarianceClient.initialize(context);
        }
        modEventBus.addListener(ForgeWandOfVariance::onBuildCreativeModeTabContents);
    }

    private static void onBuildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.wandOfVariance);
        }
    }
}
