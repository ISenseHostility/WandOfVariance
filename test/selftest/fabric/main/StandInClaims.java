package tech.jarno.wandofvariance.item;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

/** Does what a claim mod for Fabric does. There's no event for placing blocks here. */
public final class StandInClaims {

    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> SelfTest.askedToBreak(level, pos, state));
    }
}
