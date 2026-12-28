package tech.jarno.wandofvariance.item;

import net.blay09.mods.balm.world.item.BalmItemRegistrar;
import net.blay09.mods.balm.world.item.DeferredItem;

public class ModItems {

    /** Every loader adds this to the vanilla Tools &amp; Utilities tab itself, shared code has no access to that tab's output. */
    public static DeferredItem wandOfVariance;

    public static void initialize(BalmItemRegistrar items) {
        wandOfVariance = items.register("wand_of_variance", WandOfVarianceItem::new).asDeferredItem();
    }
}
