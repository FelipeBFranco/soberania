package io.github.felipebfranco.soberania.bridge.compat;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.adaptability.Foes;
import io.github.felipebfranco.soberania.bridge.adaptability.Lessons;
import io.github.felipebfranco.soberania.bridge.adaptability.Place;
import io.github.felipebfranco.soberania.bridge.adaptability.Surroundings;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Makes the Adaptability skill learn each kind of attack on its own. Every time the same attack lands, the wheel turns and that attack
 * gets weaker, until it does nothing. Bosses and other players take twice as many turns, and what is left of their blows always hurts.
 * The bearer's own hits learn too: against a foe that resists them, each turn goes further through
 * its defences. Only death forgets: neither time nor learning something else does.
 * Each turn also gives some life back. A place that kills little by little, like lava or deep water, is a race the wheel always wins: it
 * turns faster when life runs low, and cannot kill before it is learned.
 */
public final class Adaptation {
    private static final int TURNS = Lessons.TURNS;
    /** Some attacks hurt on every tick, and still teach only this often. */
    private static final int LESSON_TICKS = 20, SITUATION_LESSON_TICKS = 10;
    /** Below this part of its life, a situation teaches twice as much. */
    private static final float LOW_LIFE = 0.5F;
    private static final float HEAL = 0.3F, HEAL_GREAT = 0.1F;
    /** Life given back after a turn, as part of the whole, for each turn so far. Spread over some time. */
    private static final float RECOVERY = 0.05F;
    /** The same for each turn, against bosses and players: there are more of them. */
    private static final float RECOVERY_GREAT = 0.02F;
    private static final int RECOVERY_TICKS = 40, RECOVERY_STEP = 5;
    /** A foe resists when this much of a hit is lost on it. */
    private static final float RESISTED = 0.1F;

    private static final String ROOT = "soberania_adaptacao";
    private static final String ATTACKS = "ataques";
    private static final String FOES = "inimigos";
    private static final String PLACES = "ambientes";
    /** Where the mod of the skill keeps its own count, which it also only loses with the player's body. */
    private static final String ORIGINAL_ROOT = "tms_adaptability";
    private static final String FIRE = "fogo";

    private static final List<DamageContainer.Reduction> DEFENCES = List.of(DamageContainer.Reduction.ARMOR,
        DamageContainer.Reduction.ENCHANTMENTS, DamageContainer.Reduction.MOB_EFFECTS);

    /** Who is getting life back, how much on each step, and until when. */
    private static final Map<ServerPlayer, Recovery> RECOVERING = new HashMap<>();

    private record Recovery(float life, int until) {}

    private Adaptation() {}

    /** Only called when the mod of the skill is there. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Adaptation::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(Adaptation::onDamageDone);
        NeoForge.EVENT_BUS.addListener(Adaptation::onServerTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Adaptation::onClone);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getAmount() <= 0 || !BridgeConfig.ADAPTATION.get()) return;
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof ServerPlayer bearer && bearer != event.getEntity()) {
            int turns = turns(bearer, FOES, who(event.getEntity()));
            if (turns > 0 && AdaptabilityWatch.isOn(bearer)) {
                float kept = 1 - turns / (float) TURNS;
                for (DamageContainer.Reduction defence : DEFENCES) event.addReductionModifier(defence, (container, reduction) -> reduction * kept);
            }
        }
        if (event.getEntity() instanceof ServerPlayer fallen && source.is(DamageTypes.FELL_OUT_OF_WORLD) && Surroundings.isSafeFromVoid(fallen)) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer bearer) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            || bearer.isInvulnerableTo(source) || !AdaptabilityWatch.isOn(bearer)) return;

        LivingEntity foe = source.getEntity() instanceof LivingEntity living && living != bearer ? living : null;
        String attack = attack(source, foe);
        // The hit that teaches still hurts: what it taught is for the next one.
        double progress = Lessons.progress(bearer.getPersistentData().getCompound(ROOT), ATTACKS, attack);
        boolean great = foe != null && Foes.isGreat(foe);
        double most = great ? BridgeConfig.ADAPTATION_GREAT_MOST.get() / 100D : 1;
        boolean situation = isSituation(source);
        int step = situation && bearer.getHealth() < bearer.getMaxHealth() * LOW_LIFE ? 2 : 1;
        learn(bearer, ATTACKS, attack, name(source, foe), great, step, situation ? SITUATION_LESSON_TICKS : LESSON_TICKS);
        if (progress * most >= 1) {
            event.setCanceled(true);
            return;
        }
        float amount = event.getAmount() * (float) (1 - progress * most);
        if (situation) amount = Math.min(amount, Math.max(0, bearer.getHealth() - 1));
        event.setAmount(amount);
    }

    /** Something around the player that hurts little by little, not one big blow: lava, fire, deep water, cold, hunger, poison. */
    private static boolean isSituation(DamageSource source) {
        return source.getEntity() == null && source.getDirectEntity() == null && !source.is(DamageTypeTags.IS_FALL)
            && !source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.IS_LIGHTNING) && !source.is(DamageTypes.FLY_INTO_WALL);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        int now = event.getServer().getTickCount();
        if (RECOVERING.isEmpty() || now % RECOVERY_STEP != 0) return;
        RECOVERING.entrySet().removeIf(entry -> {
            ServerPlayer bearer = entry.getKey();
            if (bearer.isRemoved() || !bearer.isAlive() || now > entry.getValue().until()) return true;
            bearer.heal(entry.getValue().life());
            return false;
        });
    }

    private static void onDamageDone(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer bearer) || bearer == event.getEntity() || !BridgeConfig.ADAPTATION.get()) return;
        LivingEntity foe = event.getEntity();
        float lost = event.getOriginalDamage() - event.getNewDamage() - event.getBlockedDamage();
        String who = who(foe);
        // Half learned, its defences no longer show: hitting it is enough to go on.
        if (lost < event.getOriginalDamage() * RESISTED && turns(bearer, FOES, who) == 0 || !AdaptabilityWatch.isOn(bearer)) return;
        learn(bearer, FOES, who, Component.literal("defesa de ").append(foe instanceof Player ? foe.getName() : foe.getType().getDescription()), false, 1, LESSON_TICKS);
    }

    /** Only death forgets, not coming back from the End. Other mods may have copied the old player's data by now, even after death. */
    private static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        CompoundTag data = event.getEntity().getPersistentData();
        if (event.isWasDeath()) {
            data.remove(ROOT);
            return;
        }
        for (String root : List.of(ROOT, ORIGINAL_ROOT)) if (old.contains(root)) data.put(root, old.getCompound(root).copy());
    }

    private static int turns(ServerPlayer bearer, String book, String what) {
        return Lessons.turns(bearer.getPersistentData().getCompound(ROOT), book, what);
    }

    /** Whether a place, and not one foe, was fully learned. Does not look at the skill. */
    public static boolean knows(ServerPlayer bearer, Place place) {
        return Lessons.knows(bearer.getPersistentData().getCompound(ROOT), place.isAlsoDamage() ? ATTACKS : PLACES, place.key());
    }

    /** The water gives something at every turn, not only at the end. */
    public static int waterTurns(ServerPlayer bearer) {
        return turns(bearer, PLACES, Place.WATER.key());
    }

    /** The bearer is in the middle of it right now, hurt or not. */
    public static void feel(ServerPlayer bearer, Place place, int step, int lessonTicks) {
        learn(bearer, place.isAlsoDamage() ? ATTACKS : PLACES, place.key(), Component.literal(place.title()), false, step, lessonTicks);
    }

    /** For testing: as if it had never been learned. */
    public static void forget(ServerPlayer bearer) {
        bearer.getPersistentData().remove(ROOT);
    }

    /** Everything learned so far, for whoever asks. */
    public static CompoundTag learned(ServerPlayer bearer) {
        return bearer.getPersistentData().getCompound(ROOT).copy();
    }

    /** For testing: what {@link #learned} gave before. */
    public static void restore(ServerPlayer bearer, CompoundTag root) {
        if (root.isEmpty()) forget(bearer);
        else bearer.getPersistentData().put(ROOT, root);
    }

    private static void learn(ServerPlayer bearer, String book, String what, Component name, boolean great, int step, int lessonTicks) {
        CompoundTag root = bearer.getPersistentData().getCompound(ROOT);
        int of = great ? BridgeConfig.ADAPTATION_GREAT_TURNS.get() : TURNS;
        int learned = Lessons.learn(root, book, what, of, step, lessonTicks, bearer.server.overworld().getGameTime());
        if (learned == 0) return;
        bearer.getPersistentData().put(ROOT, root);

        boolean complete = learned == of;
        if (complete) {
            bearer.heal(bearer.getMaxHealth() * (great ? HEAL_GREAT : HEAL));
        } else if (book.equals(ATTACKS)) {
            float life = bearer.getMaxHealth() * (great ? RECOVERY_GREAT : RECOVERY * learned) * RECOVERY_STEP / RECOVERY_TICKS;
            RECOVERING.put(bearer, new Recovery(life, bearer.server.getTickCount() + RECOVERY_TICKS));
        }
        AdaptabilityWatch.turn(bearer, complete);
        MutableComponent news = Component.literal(complete ? "✦ Adaptação completa: " : "✦ A roda girou: ").append(name);
        if (!complete) news.append(" (" + learned + " de " + of + ")");
        else if (great && BridgeConfig.ADAPTATION_GREAT_MOST.get() < 100) news.append(", " + BridgeConfig.ADAPTATION_GREAT_MOST.get() + "% a menos");
        bearer.displayClientMessage(news.withStyle(complete ? ChatFormatting.GOLD : ChatFormatting.YELLOW), true);
        Surroundings.onLearned(bearer);
        Place place = complete && !book.equals(FOES) ? Place.of(what) : null;
        if (place != null && Surroundings.isEnabled(place)) bearer.sendSystemMessage(Component.literal("✦ " + place.gift()).withStyle(ChatFormatting.GOLD));
    }

    /** One name for each attack: what hurts, and who makes it. All fires are the same fire. */
    private static String attack(DamageSource source, LivingEntity foe) {
        String kind = source.is(DamageTypeTags.IS_FIRE) ? FIRE : source.typeHolder().unwrapKey().map(key -> key.location().toString()).orElse(source.getMsgId());
        return foe == null ? kind : kind + "/" + who(foe);
    }

    private static String who(LivingEntity foe) {
        return foe instanceof Player ? foe.getStringUUID() : EntityType.getKey(foe.getType()).toString();
    }

    private static Component name(DamageSource source, LivingEntity foe) {
        String kind = source.is(DamageTypeTags.IS_FIRE) ? "fogo" : source.is(DamageTypeTags.IS_FALL) ? "queda" : source.is(DamageTypeTags.IS_DROWNING) ? "afogamento"
            : source.is(DamageTypeTags.IS_EXPLOSION) ? "explosão" : source.is(DamageTypeTags.IS_FREEZING) ? "frio" : source.is(DamageTypeTags.IS_LIGHTNING) ? "raio"
            : source.is(DamageTypeTags.IS_PROJECTILE) ? "projétil" : source.getMsgId().contains("oxygen") ? "falta de ar" : foe != null ? "golpe" : "este dano";
        MutableComponent name = Component.literal(kind);
        return foe == null ? name : name.append(" de ").append(foe instanceof Player ? foe.getName() : foe.getType().getDescription());
    }
}
