package tech.jarno.wandofvariance.fabric;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.EmptyLoadContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.world.item.CreativeModeTabs;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.item.ModItems;

public class FabricWandOfVariance implements ModInitializer {

    @Override
    public void onInitialize() {
        Balm.initializeMod(WandOfVariance.MOD_ID, EmptyLoadContext.INSTANCE, new WandOfVariance(new FabricBlockProtection()));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(ModItems.wandOfVariance));
    }
}
