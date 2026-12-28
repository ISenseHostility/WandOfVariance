package tech.jarno.wandofvariance.item;

import net.blay09.mods.balm.api.item.BalmItems;
import net.minecraft.world.item.Item;

import static tech.jarno.wandofvariance.WandOfVariance.id;

public class ModItems {

    /** Every loader adds this to the vanilla Tools &amp; Utilities tab itself, because not every Balm version does. */
    public static Item wandOfVariance;

    public static void initialize(BalmItems items) {
        items.registerItem(location -> wandOfVariance = new WandOfVarianceItem(new Item.Properties()), id("wand_of_variance"));
    }
}
