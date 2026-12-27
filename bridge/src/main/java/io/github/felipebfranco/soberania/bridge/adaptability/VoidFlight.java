package io.github.felipebfranco.soberania.bridge.adaptability;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.compat.Adaptation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * One bearer and the void. The fall itself is the lesson: the wheel turns four times before the void begins to hurt, and from then on the
 * bearer flies, for a while. Firm ground ends the flight and gives the time back.
 */
final class VoidFlight {
    private static final int SECOND = 20;
    /** The game hurts from 64 blocks below the bottom of the world, and a long fall crosses them in a second. */
    private static final int LESSON_TICKS = 3, DEEP = 32;
    private static final double PUSH_UP = 0.6;

    private boolean flying;
    private boolean softLanding;
    /** Ticks of flight left. Below zero: as many as the config says. */
    private int left = -1;

    static boolean isBelow(ServerPlayer player) {
        return player.getY() < player.level().getMinBuildHeight() - 1;
    }

    boolean hasTime() {
        return left != 0 && BridgeConfig.VOID_FLIGHT.get() > 0;
    }

    boolean landsSoftly() {
        return softLanding;
    }

    void tick(ServerPlayer player) {
        boolean below = isBelow(player);
        if (!flying && !below) {
            if (left >= 0 && isOnFirmGround(player)) {
                left = -1;
                softLanding = false;
            }
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
            stop(player);
            return;
        }
        if (!flying) {
            if (!hasTime()) return;
            if (!Adaptation.knows(player, Place.VOID)) {
                Adaptation.feel(player, Place.VOID, player.getY() < player.level().getMinBuildHeight() - DEEP ? 2 : 1, LESSON_TICKS);
                if (!Adaptation.knows(player, Place.VOID)) return;
            }
            start(player);
        }
        if (!below && isOnFirmGround(player)) {
            stop(player);
            return;
        }
        // Letting go of the flight down there would only be a mistake.
        if (below && !player.getAbilities().flying) takeOff(player);
        if (left % SECOND == 0) {
            player.displayClientMessage(Component.literal("✦ Voo do vazio: " + left / SECOND + " s").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        if (--left <= 0) {
            left = 0;
            stop(player);
        }
    }

    private static boolean isOnFirmGround(ServerPlayer player) {
        return player.onGround() || player.isInWater() || player.isPassenger();
    }

    private void start(ServerPlayer player) {
        if (player.isPassenger()) player.stopRiding();
        if (left < 0) left = BridgeConfig.VOID_FLIGHT.get() * SECOND;
        flying = true;
        softLanding = true;
        Surroundings.modify(player, NeoForgeMod.CREATIVE_FLIGHT, 1);
        takeOff(player);
    }

    private static void takeOff(ServerPlayer player) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.setDeltaMovement(player.getDeltaMovement().x, PUSH_UP, player.getDeltaMovement().z);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    void stop(ServerPlayer player) {
        if (!flying) return;
        flying = false;
        Surroundings.modify(player, NeoForgeMod.CREATIVE_FLIGHT, 0);
        // Whoever can fly for another reason goes on flying.
        if (!player.mayFly()) player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.resetFallDistance();
    }

    String describe() {
        return (flying ? "voando" : "sem voar") + ", tempo " + (left < 0 ? "cheio" : left / SECOND + " s");
    }
}
