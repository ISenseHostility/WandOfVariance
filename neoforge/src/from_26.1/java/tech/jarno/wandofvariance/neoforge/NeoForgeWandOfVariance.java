package tech.jarno.wandofvariance.neoforge;

import net.blay09.mods.balm.Balm;
import net.blay09.mods.balm.neoforge.platform.runtime.NeoForgeLoadContext;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.item.ModItems;

@Mod(WandOfVariance.MOD_ID)
public class NeoForgeWandOfVariance {

    public NeoForgeWandOfVariance(ModContainer modContainer, IEventBus modEventBus) {
        Balm.initializeMod(WandOfVariance.MOD_ID, new NeoForgeLoadContext(modContainer, modEventBus), new WandOfVariance(new NeoForgeBlockProtection()));
        modEventBus.addListener(NeoForgeWandOfVariance::onBuildCreativeModeTabContents);
    }

    private static void onBuildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.wandOfVariance);
        }
    }
}
