package tech.jarno.wandofvariance.forge.client;

import net.blay09.mods.balm.client.BalmClient;
import net.blay09.mods.balm.forge.platform.runtime.ForgeLoadContext;
import tech.jarno.wandofvariance.WandOfVariance;
import tech.jarno.wandofvariance.client.WandOfVarianceClient;

/** Kept in its own class so the dedicated server never loads client classes. */
public final class ForgeWandOfVarianceClient {

    private ForgeWandOfVarianceClient() {
    }

    public static void initialize(ForgeLoadContext context) {
        BalmClient.initializeMod(WandOfVariance.MOD_ID, context, new WandOfVarianceClient());
    }
}
