package tech.jarno.wandofvariance.item;

import net.blay09.mods.balm.api.item.BalmItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import static tech.jarno.wandofvariance.WandOfVariance.id;

public class ModItems {

    public static Item wandOfVariance;

    public static void initialize(BalmItems items) {
        items.registerItem(location -> wandOfVariance = new WandOfVarianceItem(new Item.Properties()), id("wand_of_variance"));
        items.addToCreativeModeTab(ResourceLocation.tryBuild("minecraft", "tools_and_utilities"), () -> new ItemLike[]{wandOfVariance});
    }
}
