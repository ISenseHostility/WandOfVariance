package tech.jarno.wandofvariance.item;

import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.level.BlockEvent;

import java.util.function.Predicate;

/** Does what a claim mod for Forge does. */
public final class StandInClaims {

    public static void register() {
        SelfTest.asksToPlace = true;
        Predicate<BlockEvent.BreakEvent> onBreak = event -> {
            boolean allowed = SelfTest.askedToBreak((Level) event.getLevel(), event.getPos(), event.getState());
            if (!allowed && event.getPos().getZ() < 0) {
                // The other way to refuse, without cancelling
                event.setResult(Result.DENY);
                return false;
            }
            return !allowed;
        };
        Predicate<BlockEvent.EntityPlaceEvent> onPlace = event ->
                !SelfTest.askedToPlace((Level) event.getLevel(), event.getPos(), event.getPlacedBlock());
        BlockEvent.BreakEvent.BUS.addListener(onBreak);
        BlockEvent.EntityPlaceEvent.BUS.addListener(onPlace);
    }
}
