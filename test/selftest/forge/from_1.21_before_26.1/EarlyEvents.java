package tech.jarno.wandofvariance.item;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import tech.jarno.wandofvariance.WandOfVariance;

/**
 * Forge for 1.21.1 opens the world of --quickPlaySingleplayer just before it starts its events. The world then has no fuel
 * for furnaces, no changes to loot and no permissions. Players open their world later, so the client test starts them first.
 */
@Mod.EventBusSubscriber(modid = WandOfVariance.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EarlyEvents {

    @SubscribeEvent
    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        MinecraftForge.EVENT_BUS.start();
    }
}
