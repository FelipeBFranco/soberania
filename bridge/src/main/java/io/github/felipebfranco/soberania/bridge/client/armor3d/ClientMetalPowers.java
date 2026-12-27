package io.github.felipebfranco.soberania.bridge.client.armor3d;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.MetalPowerPayload;
import io.github.felipebfranco.soberania.bridge.tiers.RoyalArmor;
import io.github.felipebfranco.soberania.bridge.tiers.RoyalMetal;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What the server said of each armor, and how far each movement has gone. Only the players around are here. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ClientMetalPowers {
    private static final double SEEN_FROM = 40;
    private static final float OPENS = 0.12F, CLOSES = 0.06F, LEAVES = 0.2F, LANDS = 0.12F;

    private static final class Wearer {
        int metal = -1, charge, left, whole = 1;
        float surge, surgeBefore, air, airBefore;
    }

    private static final Int2ObjectMap<Wearer> WEARERS = new Int2ObjectOpenHashMap<>();
    /** The game's clock when the gauge last moved. */
    private static long movedAt = Long.MIN_VALUE / 2;

    private ClientMetalPowers() {}

    public static void receive(MetalPowerPayload payload) {
        Wearer wearer = WEARERS.computeIfAbsent(payload.playerId(), id -> new Wearer());
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getId() == payload.playerId() && (payload.charge() > wearer.charge || payload.surge() > 0)) movedAt = net.minecraft.Util.getMillis();
        wearer.metal = payload.metal();
        wearer.charge = payload.charge();
        wearer.left = payload.surge();
        if (payload.surge() > 0) wearer.whole = Math.max(1, payload.surge());
    }

    static float surge(LivingEntity body, float partial) {
        Wearer wearer = WEARERS.isEmpty() ? null : WEARERS.get(body.getId());
        return wearer == null ? 0 : smooth(Mth.lerp(partial, wearer.surgeBefore, wearer.surge));
    }

    static float air(LivingEntity body, float partial) {
        Wearer wearer = WEARERS.isEmpty() ? null : WEARERS.get(body.getId());
        return wearer == null ? 0 : smooth(Mth.lerp(partial, wearer.airBefore, wearer.air));
    }

    private static float smooth(float at) {
        return at * at * (3 - 2 * at);
    }

    // For the gauge.

    static int metal() {
        Wearer own = own();
        return own == null ? -1 : own.metal;
    }

    static float charge() {
        Wearer own = own();
        return own == null ? 0 : own.charge / 100F;
    }

    /** How much of the special state is left, or 0. */
    static float left() {
        Wearer own = own();
        return own == null ? 0 : own.left / (float) own.whole;
    }

    static long movedAt() {
        return movedAt;
    }

    private static Wearer own() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null ? null : WEARERS.get(minecraft.player.getId());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused()) return;
        for (AbstractClientPlayer player : minecraft.level.players()) {
            Wearer wearer = WEARERS.get(player.getId());
            if (!(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof RoyalArmor piece)) {
                if (wearer != null) WEARERS.remove(player.getId());
                continue;
            }
            if (wearer == null) WEARERS.put(player.getId(), wearer = new Wearer());
            if (wearer.left > 0) wearer.left--;
            wearer.surgeBefore = wearer.surge;
            wearer.surge = Mth.clamp(wearer.surge + (wearer.left > 0 ? OPENS : -CLOSES), 0, 1);
            wearer.airBefore = wearer.air;
            wearer.air = Mth.clamp(wearer.air + (!player.onGround() && !player.isInWater() && !player.isPassenger() ? LEAVES : -LANDS), 0, 1);
            switch (piece.metal) {
                case STIFLERITA -> steam(minecraft, player, wearer);
                case VELARITA, SOBERANIO -> glitter(minecraft, player, wearer, piece.metal == RoyalMetal.SOBERANIO);
            }
        }
        KneelPose.tick(minecraft.level);
    }

    /** Whether somebody around is in the special state. */
    static boolean isAnySurging() {
        for (Wearer wearer : WEARERS.values()) if (wearer.left > 0) return true;
        return false;
    }

    private static boolean hidesPuffs(Minecraft minecraft, AbstractClientPlayer player) {
        // Over one's own eyes they would only be in the way.
        return !BridgeConfig.METAL_MOTION.get() || player.isInvisible() || player == minecraft.player && minecraft.options.getCameraType().isFirstPerson()
            || minecraft.gameRenderer.getMainCamera().getPosition().distanceToSqr(player.position()) > SEEN_FROM * SEEN_FROM;
    }

    /** Sparks around whoever resonates; around a crown, a ring of gold on the ground that goes up. */
    private static void glitter(Minecraft minecraft, AbstractClientPlayer player, Wearer wearer, boolean crown) {
        if (wearer.left <= 0 || player.tickCount % 2 != 0 || hidesPuffs(minecraft, player)) return;
        RandomSource random = player.getRandom();
        for (int i = 0; i < (crown ? 3 : 2); i++) {
            float turn = player.tickCount * 0.25F + i * Mth.TWO_PI / 3, wide = crown ? 1.5F : 1;
            minecraft.level.addParticle(crown ? ArmorEffects.dust(2) : ArmorEffects.dust(1), player.getX() + Mth.cos(turn) * wide, player.getY() + (crown ? 0.1 : 0.4 + 1.4 * random.nextFloat()), player.getZ() + Mth.sin(turn) * wide, 0, 0.05, 0);
        }
        if (crown && random.nextInt(3) == 0) minecraft.level.addParticle(ParticleTypes.END_ROD, player.getRandomX(1.2), player.getY() + 0.1, player.getRandomZ(1.2), 0, 0.09, 0);
    }

    /** Puffs from the two chimneys: now and then on the run, all the time when the boiler is full. */
    private static void steam(Minecraft minecraft, AbstractClientPlayer player, Wearer wearer) {
        boolean full = wearer.left > 0;
        if (!full && (!player.isSprinting() || player.tickCount % 7 != 0) || full && player.tickCount % 2 != 0) return;
        if (hidesPuffs(minecraft, player)) return;
        RandomSource random = player.getRandom();
        float size = player.getScale(), turn = player.yBodyRot * Mth.DEG_TO_RAD;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = player.position().add(new Vec3(side * 0.18, 1.55, -0.3).scale(size).yRot(-turn));
            minecraft.level.addParticle(full ? ParticleTypes.CLOUD : ParticleTypes.SMOKE, at.x, at.y, at.z, (random.nextFloat() - 0.5F) * 0.03, full ? 0.12 : 0.05, (random.nextFloat() - 0.5F) * 0.03);
        }
        if (full && random.nextInt(4) == 0) minecraft.level.addParticle(ParticleTypes.SMALL_FLAME, player.getRandomX(0.6), player.getY(0.4 + 0.4 * random.nextFloat()), player.getRandomZ(0.6), 0, 0.03, 0);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        WEARERS.clear();
        KneelPose.clear();
        movedAt = Long.MIN_VALUE / 2;
    }
}
