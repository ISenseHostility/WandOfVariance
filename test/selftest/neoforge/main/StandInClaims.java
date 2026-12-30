package tech.jarno.wandofvariance.item;

import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Does what a claim mod for NeoForge does. */
public final class StandInClaims {

    @SuppressWarnings("unchecked")
    public static void register() throws ClassNotFoundException {
        SelfTest.asksToPlace = true;
        Class<?> breakEvent;
        try {
            breakEvent = Class.forName("net.neoforged.neoforge.event.level.block.BreakBlockEvent");
        } catch (ClassNotFoundException e) {
            breakEvent = Class.forName("net.neoforged.neoforge.event.level.BlockEvent$BreakEvent");
        }
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, (Class<BlockEvent>) breakEvent, event -> {
            if (!SelfTest.askedToBreak((Level) event.getLevel(), event.getPos(), event.getState())) {
                ((ICancellableEvent) event).setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, BlockEvent.EntityPlaceEvent.class, event -> {
            if (!SelfTest.askedToPlace((Level) event.getLevel(), event.getPos(), event.getPlacedBlock())) {
                event.setCanceled(true);
            }
        });
    }
}
