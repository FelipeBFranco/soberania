package io.github.felipebfranco.soberania.bridge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * How the emperor's weapon floats beside the throne: it rises and sinks, sways, turns, and loose pieces circle it. Each movement has its own
 * period in whole ticks and ends where it began, so the count of ticks may grow forever without a jump or losing precision.
 * Every number comes from {@code tools/capital/imperador.py}, in pixels, degrees and ticks.
 */
record Scepter(float x, float y, float z, Swing bob, Swing tilt, int spin, int shards, Swing shardBob, int halo, int beat) {
    /** How dark the core gets between beats. */
    private static final float DIMMEST = 0.25F;

    /** So much to each side, once per period. */
    record Swing(float reach, int period) {
        private static Swing of(JsonObject file, String key) {
            JsonArray pair = file.getAsJsonArray(key);
            return new Swing(pair.get(0).getAsFloat(), pair.get(1).getAsInt());
        }
    }

    static Scepter of(JsonObject file) {
        JsonArray pivot = file.getAsJsonArray("pivot");
        return new Scepter(pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat(), Swing.of(file, "bob"), Swing.of(file, "tilt"),
            file.get("spin").getAsInt(), file.get("shards").getAsInt(), Swing.of(file, "shard_bob"), file.get("halo").getAsInt(), file.get("beat").getAsInt());
    }

    /** Puts the weapon, and what circles it, where they are at this moment. */
    void pose(ModelPart weapon, ModelPart shardRing, ModelPart haloRing, int ticks, float partialTick) {
        float sway = phase(ticks, partialTick, tilt.period);
        float reach = tilt.reach * Mth.DEG_TO_RAD;
        weapon.setPos(x, y + bob.reach * sin(phase(ticks, partialTick, bob.period)), z);
        weapon.setRotation(reach * sin(sway), phase(ticks, partialTick, spin), reach * cos(sway));
        shardRing.setPos(0, shardBob.reach * sin(phase(ticks, partialTick, shardBob.period)), 0);
        shardRing.setRotation(0, phase(ticks, partialTick, shards), 0);
        haloRing.setRotation(0, -phase(ticks, partialTick, halo), 0);
    }

    /** The light of the core, up to 1. */
    float glow(int ticks, float partialTick) {
        return DIMMEST + (1 - DIMMEST) * (0.5F + 0.5F * sin(phase(ticks, partialTick, beat)));
    }

    /** From 0 to a full turn, in radians. */
    static float phase(int ticks, float partialTick, int period) {
        return Mth.TWO_PI * (Math.floorMod(ticks, period) + partialTick) / period;
    }

    // The game's own sine is a table, whose steps would show in something this slow.
    private static float sin(float angle) {
        return (float) Math.sin(angle);
    }

    private static float cos(float angle) {
        return (float) Math.cos(angle);
    }
}
