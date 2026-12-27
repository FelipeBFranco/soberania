package io.github.felipebfranco.soberania.bridge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * How the emperor's weapon floats beside the throne: it rises and sinks, and swings a little to each side of its profile, so that its shape is
 * always told. Mana runs along the blade and the core beats. Each movement has its own period in whole ticks and ends where it began, so the
 * count of ticks may grow forever without a jump or losing precision. Every number comes from {@code tools/capital/imperador.py}, in pixels, degrees and ticks.
 *
 * @param blade the edge of the blade, corner by corner, from the grip up
 */
record Disassembler(Vector3f pivot, float bob, int bobPeriod, float rest, float swing, int swingPeriod, int beat, int flow, float[][] blade) {
    /** How dark the light gets between beats, and between two waves of mana. */
    private static final float DIMMEST = 0.25F;
    /** Ten pixels of the emperor are a block, and his feet are at this height of the model. */
    private static final float BLOCK = 10;
    private static final float FEET = 24.016F;
    private static final int MOTE_EVERY = 14;
    private static final DustParticleOptions MANA = new DustParticleOptions(new Vector3f(0.66F, 0.3F, 1), 0.5F);

    static Disassembler of(JsonObject file) {
        JsonArray pivot = file.getAsJsonArray("pivot"), bob = file.getAsJsonArray("bob"), yaw = file.getAsJsonArray("yaw"), edge = file.getAsJsonArray("blade");
        float[][] blade = new float[edge.size()][];
        for (int i = 0; i < blade.length; i++) blade[i] = new float[]{number(edge.get(i).getAsJsonArray(), 0), number(edge.get(i).getAsJsonArray(), 1)};
        return new Disassembler(new Vector3f(number(pivot, 0), number(pivot, 1), number(pivot, 2)), number(bob, 0), bob.get(1).getAsInt(),
            number(yaw, 0), number(yaw, 1), yaw.get(2).getAsInt(), file.get("beat").getAsInt(), file.get("flow").getAsInt(), blade);
    }

    private static float number(JsonArray array, int index) {
        return array.get(index).getAsFloat();
    }

    /** Puts the weapon where it is at this moment. */
    void pose(ModelPart weapon, int ticks, float partialTick) {
        weapon.setPos(pivot.x, height(ticks, partialTick), pivot.z);
        weapon.setRotation(0, turn(ticks, partialTick), 0);
    }

    private float height(int ticks, float partialTick) {
        return pivot.y + bob * sin(phase(ticks, partialTick, bobPeriod));
    }

    private float turn(int ticks, float partialTick) {
        return (rest + swing * sin(phase(ticks, partialTick, swingPeriod))) * Mth.DEG_TO_RAD;
    }

    /** The light of the core, up to 1. */
    float glow(int ticks, float partialTick) {
        return DIMMEST + (1 - DIMMEST) * (0.5F + 0.5F * sin(phase(ticks, partialTick, beat)));
    }

    /** The light of one piece of the mana, up to 1. One wave at a time goes from the end of the barrel to the tip of the blade. */
    float flow(int piece, int pieces, int ticks, float partialTick) {
        float wave = 0.5F + 0.5F * sin(phase(ticks, partialTick, flow) - Mth.TWO_PI * piece / pieces);
        return DIMMEST + (1 - DIMMEST) * wave * wave;
    }

    /** A point of the edge of the blade, from 0 to 1 along it, in blocks from the feet of an emperor who faces south. */
    Vec3 edge(float along, int ticks, float partialTick) {
        float at = Mth.clamp(along, 0, 1) * (blade.length - 1);
        int i = Math.min((int) at, blade.length - 2);
        float x = Mth.lerp(at - i, blade[i][0], blade[i + 1][0]), y = Mth.lerp(at - i, blade[i][1], blade[i + 1][1]), turn = turn(ticks, partialTick);
        return new Vec3(pivot.x + x * Math.cos(turn), FEET - height(ticks, partialTick) - y, x * Math.sin(turn) - pivot.z).scale(1 / BLOCK);
    }

    /** Now and then a mote of mana comes off the blade. */
    void shed(SoberaniaNpc npc) {
        RandomSource random = npc.getRandom();
        if (random.nextInt(MOTE_EVERY) != 0) return;
        Vec3 at = npc.position().add(edge(random.nextFloat(), npc.tickCount, 0).yRot(-npc.yBodyRot * Mth.DEG_TO_RAD));
        npc.level().addParticle(MANA, at.x, at.y, at.z, 0, 0, 0);
    }

    /** From 0 to a full turn, in radians. */
    private static float phase(int ticks, float partialTick, int period) {
        return Mth.TWO_PI * (Math.floorMod(ticks, period) + partialTick) / period;
    }

    /** The game's own sine is a table, whose steps would show in something this slow. */
    private static float sin(float angle) {
        return (float) Math.sin(angle);
    }
}
