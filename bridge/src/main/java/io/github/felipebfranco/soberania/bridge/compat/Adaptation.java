package io.github.felipebfranco.soberania.bridge.compat;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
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
 * gets weaker, until it does nothing. The bearer's own hits learn too: against a foe that resists them, each turn goes further through
 * its defences. Death forgets everything, time forgets what is not repeated, and only a few things stay fully learned at once.
 * Each turn also gives some life back. A place that kills little by little, like lava or deep water, is a race the wheel always wins: it
 * turns faster when life runs low, and cannot kill before it is learned.
 */
public final class Adaptation {
    /** Turns until something is fully learned. */
    private static final int TURNS = 4;
    private static final int KEPT = 4, KEPT_MASTERED = 6;
    /** Some attacks hurt on every tick, and still teach only this often. */
    private static final int LESSON_TICKS = 20, SITUATION_LESSON_TICKS = 10;
    /** Below this part of its life, a situation teaches twice as much. */
    private static final float LOW_LIFE = 0.5F;
    /** One day of the world without that attack, and it is forgotten. */
    private static final int MEMORY_TICKS = 24000;
    private static final float HEAL = 0.3F;
    /** Life given back after a turn, as part of the whole, for each turn so far. Spread over some time. */
    private static final float RECOVERY = 0.05F;
    private static final int RECOVERY_TICKS = 40, RECOVERY_STEP = 5;
    /** A foe resists when this much of a hit is lost on it. */
    private static final float RESISTED = 0.1F;

    private static final String ROOT = "soberania_adaptacao";
    private static final String ATTACKS = "ataques";
    private static final String FOES = "inimigos";
    private static final String COUNT = "giros";
    private static final String WHEN = "quando";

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
        if (!(event.getEntity() instanceof ServerPlayer bearer) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            || bearer.isInvulnerableTo(source) || !AdaptabilityWatch.isOn(bearer)) return;

        LivingEntity foe = source.getEntity() instanceof LivingEntity living && living != bearer ? living : null;
        String attack = attack(source, foe);
        // The hit that teaches still hurts: what it taught is for the next one.
        int turns = turns(bearer, ATTACKS, attack);
        boolean situation = isSituation(source);
        int step = situation && bearer.getHealth() < bearer.getMaxHealth() * LOW_LIFE ? 2 : 1;
        learn(bearer, ATTACKS, attack, name(source, foe), step, situation ? SITUATION_LESSON_TICKS : LESSON_TICKS);
        if (turns >= TURNS) {
            event.setCanceled(true);
            return;
        }
        float amount = event.getAmount() * (1 - turns / (float) TURNS);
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
        // Once learned, its defences no longer show: hitting it is enough to keep it in mind.
        if (lost < event.getOriginalDamage() * RESISTED && turns(bearer, FOES, who) == 0 || !AdaptabilityWatch.isOn(bearer)) return;
        learn(bearer, FOES, who, Component.literal("defesa de ").append(foe instanceof Player ? foe.getName() : foe.getType().getDescription()), 1, LESSON_TICKS);
    }

    /** Only death forgets, not coming back from the End. Other mods may have copied the old player's data by now, even after death. */
    private static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (event.isWasDeath()) event.getEntity().getPersistentData().remove(ROOT);
        else if (old.contains(ROOT)) event.getEntity().getPersistentData().put(ROOT, old.getCompound(ROOT));
    }

    /** How far something was learned, or nothing if it was too long ago. */
    private static int turns(ServerPlayer bearer, String book, String what) {
        CompoundTag page = bearer.getPersistentData().getCompound(ROOT).getCompound(book).getCompound(what);
        return isForgotten(bearer, page) ? 0 : page.getInt(COUNT);
    }

    private static boolean isForgotten(ServerPlayer bearer, CompoundTag page) {
        return Math.abs(now(bearer) - page.getLong(WHEN)) > MEMORY_TICKS;
    }

    private static void learn(ServerPlayer bearer, String book, String what, Component name, int step, int lessonTicks) {
        CompoundTag root = bearer.getPersistentData().getCompound(ROOT);
        CompoundTag pages = root.getCompound(book);
        CompoundTag page = pages.getCompound(what);
        int turns = isForgotten(bearer, page) ? 0 : page.getInt(COUNT);
        if (turns > 0 && now(bearer) - page.getLong(WHEN) < lessonTicks) return;

        page.putLong(WHEN, now(bearer));
        int learned = Math.min(TURNS, turns + step);
        page.putInt(COUNT, learned);
        pages.put(what, page);
        root.put(book, pages);
        bearer.getPersistentData().put(ROOT, root);
        if (turns == TURNS) return;

        boolean complete = learned == TURNS;
        if (complete) {
            makeRoom(bearer, pages);
            bearer.heal(bearer.getMaxHealth() * HEAL);
        } else if (book.equals(ATTACKS)) {
            float life = bearer.getMaxHealth() * RECOVERY * learned * RECOVERY_STEP / RECOVERY_TICKS;
            RECOVERING.put(bearer, new Recovery(life, bearer.server.getTickCount() + RECOVERY_TICKS));
        }
        AdaptabilityWatch.turn(bearer, complete);
        MutableComponent news = Component.literal(complete ? "✦ Adaptação completa: " : "✦ A roda girou: ").append(name);
        if (!complete) news.append(" (" + learned + " de " + TURNS + ")");
        bearer.displayClientMessage(news.withStyle(complete ? ChatFormatting.GOLD : ChatFormatting.YELLOW), true);
    }

    /** Drops what is forgotten, and the oldest lessons once there are too many. */
    private static void makeRoom(ServerPlayer bearer, CompoundTag pages) {
        List.copyOf(pages.getAllKeys()).stream().filter(key -> isForgotten(bearer, pages.getCompound(key))).forEach(pages::remove);
        int kept = AdaptabilityWatch.isMastered(bearer) ? KEPT_MASTERED : KEPT;
        List<String> complete = pages.getAllKeys().stream().filter(key -> pages.getCompound(key).getInt(COUNT) >= TURNS)
            .sorted((a, b) -> Long.compare(pages.getCompound(b).getLong(WHEN), pages.getCompound(a).getLong(WHEN))).toList();
        complete.stream().skip(kept).forEach(pages::remove);
    }

    private static long now(ServerPlayer bearer) {
        return bearer.server.overworld().getGameTime();
    }

    /** One name for each attack: what hurts, and who makes it. All fires are the same fire. */
    private static String attack(DamageSource source, LivingEntity foe) {
        String kind = source.is(DamageTypeTags.IS_FIRE) ? "fogo" : source.typeHolder().unwrapKey().map(key -> key.location().toString()).orElse(source.getMsgId());
        return foe == null ? kind : kind + "/" + who(foe);
    }

    private static String who(LivingEntity foe) {
        return foe instanceof Player ? foe.getStringUUID() : EntityType.getKey(foe.getType()).toString();
    }

    private static Component name(DamageSource source, LivingEntity foe) {
        String kind = source.is(DamageTypeTags.IS_FIRE) ? "fogo" : source.is(DamageTypeTags.IS_FALL) ? "queda" : source.is(DamageTypeTags.IS_DROWNING) ? "afogamento"
            : source.is(DamageTypeTags.IS_EXPLOSION) ? "explosão" : source.is(DamageTypeTags.IS_FREEZING) ? "frio" : source.is(DamageTypeTags.IS_LIGHTNING) ? "raio"
            : source.is(DamageTypeTags.IS_PROJECTILE) ? "projétil" : foe != null ? "golpe" : "este dano";
        MutableComponent name = Component.literal(kind);
        return foe == null ? name : name.append(" de ").append(foe instanceof Player ? foe.getName() : foe.getType().getDescription());
    }
}
