package tech.jarno.wandofvariance.neoforge.client;

import net.blay09.mods.balm.api.client.BalmClient;
import net.blay09.mods.balm.neoforge.NeoForgeLoadContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.client.WandOfVarianceClient;

/** Client-only entry point; NeoForge never loads this class on a dedicated server. */
@Mod(value = WandOfVariance.MOD_ID, dist = Dist.CLIENT)
public class NeoForgeWandOfVarianceClient {

    public NeoForgeWandOfVarianceClient(IEventBus modEventBus) {
        BalmClient.initializeMod(WandOfVariance.MOD_ID, new NeoForgeLoadContext(modEventBus), new WandOfVarianceClient());
    }
}
