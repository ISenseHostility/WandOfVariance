package tech.jarno.wandofvariance.item;

import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;

/** Does what a claim mod for Forge does. */
public final class StandInClaims {

    public static void register() {
        SelfTest.asksToPlace = true;
        MinecraftForge.EVENT_BUS.addListener((BlockEvent.BreakEvent event) -> {
            if (!SelfTest.askedToBreak((Level) event.getLevel(), event.getPos(), event.getState())) {
                event.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (!SelfTest.askedToPlace((Level) event.getLevel(), event.getPos(), event.getPlacedBlock())) {
                event.setCanceled(true);
            }
        });
    }
}
