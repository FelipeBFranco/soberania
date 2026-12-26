package io.github.felipebfranco.soberania.bridge.compat;

import io.github.felipebfranco.soberania.bridge.network.AdaptationPayload;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Notices when the Adaptability skill of Tensura: More Skills adapts to a hit, so that everyone near sees it. The skill counts in the
 * player's persistent data while the hit comes in: this only reads those numbers, before the hit and at the end of the tick.
 * Only registered when that mod is there.
 */
public final class AdaptabilityWatch {
    public static final String MOD_ID = "tensuramoreskills";

    private static final String ROOT = "tms_adaptability";
    private static final String STACKS = "drStacks";
    private static final String SEVER_IMMUNE = "severImmune";
    /** Lava and fire hit every tick: whatever is learned in this many ticks is shown as one step. */
    private static final int GAP_TICKS = 8;

    /** Players hit just now, with the numbers from before the hit. Empty when nobody is being hurt. */
    private static final Map<ServerPlayer, Before> HIT = new HashMap<>();

    private record Before(int stacks, boolean immune, int checkAt) {
        static Before read(ServerPlayer player, int checkAt) {
            CompoundTag root = player.getPersistentData().getCompound(ROOT);
            return new Before(root.getInt(STACKS), root.getBoolean(SEVER_IMMUNE), checkAt);
        }
    }

    private AdaptabilityWatch() {}

    public static void register() {
        // The skill counts at the lowest priority.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, AdaptabilityWatch::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(AdaptabilityWatch::onServerTick);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !HIT.containsKey(player)) {
            HIT.put(player, Before.read(player, 0));
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (HIT.isEmpty()) return;
        int now = event.getServer().getTickCount();
        HIT.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            Before before = entry.getValue();
            if (player.isRemoved() || !player.isAlive()) return true;
            if (now < before.checkAt()) return false;

            Before after = Before.read(player, now + GAP_TICKS);
            boolean becameImmune = after.immune() && !before.immune();
            if (after.stacks() <= before.stacks() && !becameImmune) return true;
            AdaptationPayload.sendNear(player, becameImmune);
            entry.setValue(after);
            return false;
        });
    }
}
