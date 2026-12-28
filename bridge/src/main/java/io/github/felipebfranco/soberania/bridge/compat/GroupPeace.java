package io.github.felipebfranco.soberania.bridge.compat;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * Players of the same group do not hurt each other by hand, with whatever they hold. The blow stops before it begins, so that nothing of
 * the weapon goes through: no push, no fire, no enchantment. What flies or is cast is another matter, and so are the creatures of a friend.
 */
public final class GroupPeace {
    private GroupPeace() {}

    /** Whether a blow of the first one does nothing to the other. */
    public static boolean spares(Player striker, Entity other) {
        return other instanceof Player && other != striker && !striker.level().isClientSide() && BridgeConfig.GROUP_PEACE.get()
            && TeamCompat.sameGroup(striker.getUUID(), other.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlow(AttackEntityEvent event) {
        if (spares(event.getEntity(), event.getTarget())) event.setCanceled(true);
    }
}
