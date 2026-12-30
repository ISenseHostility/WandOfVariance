package tech.jarno.wandofvariance.fabric;

import net.blay09.mods.balm.Balm;
import net.blay09.mods.balm.fabric.platform.runtime.FabricLoadContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.CreativeModeTabs;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.item.ModItems;

public class FabricWandOfVariance implements ModInitializer {

    @Override
    public void onInitialize() {
        Balm.initializeMod(WandOfVariance.MOD_ID, FabricLoadContext.INSTANCE, new WandOfVariance(new FabricBlockProtection()));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(ModItems.wandOfVariance));
    }
}
