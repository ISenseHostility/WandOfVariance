package tech.jarno.wandofvariance.neoforge.client;

import net.blay09.mods.balm.client.BalmClient;
import net.blay09.mods.balm.neoforge.platform.runtime.NeoForgeLoadContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.client.WandOfVarianceClient;

/** Client-only entry point; NeoForge never loads this class on a dedicated server. */
@Mod(value = WandOfVariance.MOD_ID, dist = Dist.CLIENT)
public class NeoForgeWandOfVarianceClient {

    public NeoForgeWandOfVarianceClient(ModContainer modContainer, IEventBus modEventBus) {
        BalmClient.initializeMod(WandOfVariance.MOD_ID, new NeoForgeLoadContext(modContainer, modEventBus), new WandOfVarianceClient());
    }
}
