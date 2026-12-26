package io.github.felipebfranco.soberania.bridge.compat;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/**
 * Makes the Adaptability skill learn each kind of attack on its own. Every time the same attack lands, the wheel turns and that attack
 * gets weaker, until it does nothing. The bearer's own hits learn too: against a foe that resists them, each turn goes further through
 * its defences. Death forgets everything, time forgets what is not repeated, and only a few things stay fully learned at once.
 */
public final class Adaptation {
    /** Turns until something is fully learned. */
    private static final int TURNS = 4;
    private static final int KEPT = 4, KEPT_MASTERED = 6;
    /** Fire and lava hurt all the time: they teach once a second. */
    private static final int LESSON_TICKS = 20;
    /** One day of the world without that attack, and it is forgotten. */
    private static final int MEMORY_TICKS = 24000;
    private static final float HEAL = 0.3F;
    /** A foe resists when this much of a hit is lost on it. */
    private static final float RESISTED = 0.1F;

    private static final String ROOT = "soberania_adaptacao";
    private static final String ATTACKS = "ataques";
    private static final String FOES = "inimigos";
    private static final String COUNT = "giros";
    private static final String WHEN = "quando";

    private static final List<DamageContainer.Reduction> DEFENCES = List.of(DamageContainer.Reduction.ARMOR,
        DamageContainer.Reduction.ENCHANTMENTS, DamageContainer.Reduction.MOB_EFFECTS);

    private Adaptation() {}

    /** Only called when the mod of the skill is there. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Adaptation::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(Adaptation::onDamageDone);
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
        learn(bearer, ATTACKS, attack, name(source, foe));
        if (turns >= TURNS) event.setCanceled(true);
        else event.setAmount(event.getAmount() * (1 - turns / (float) TURNS));
    }

    private static void onDamageDone(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer bearer) || bearer == event.getEntity() || !BridgeConfig.ADAPTATION.get()) return;
        LivingEntity foe = event.getEntity();
        float lost = event.getOriginalDamage() - event.getNewDamage() - event.getBlockedDamage();
        String who = who(foe);
        // Once learned, its defences no longer show: hitting it is enough to keep it in mind.
        if (lost < event.getOriginalDamage() * RESISTED && turns(bearer, FOES, who) == 0 || !AdaptabilityWatch.isOn(bearer)) return;
        learn(bearer, FOES, who, Component.literal("defesa de ").append(foe instanceof Player ? foe.getName() : foe.getType().getDescription()));
    }

    /** How far something was learned, or nothing if it was too long ago. */
    private static int turns(ServerPlayer bearer, String book, String what) {
        CompoundTag page = bearer.getPersistentData().getCompound(ROOT).getCompound(book).getCompound(what);
        return isForgotten(bearer, page) ? 0 : page.getInt(COUNT);
    }

    private static boolean isForgotten(ServerPlayer bearer, CompoundTag page) {
        return Math.abs(now(bearer) - page.getLong(WHEN)) > MEMORY_TICKS;
    }

    private static void learn(ServerPlayer bearer, String book, String what, Component name) {
        CompoundTag root = bearer.getPersistentData().getCompound(ROOT);
        CompoundTag pages = root.getCompound(book);
        CompoundTag page = pages.getCompound(what);
        int turns = isForgotten(bearer, page) ? 0 : page.getInt(COUNT);
        if (turns > 0 && now(bearer) - page.getLong(WHEN) < LESSON_TICKS) return;

        page.putLong(WHEN, now(bearer));
        page.putInt(COUNT, Math.min(TURNS, turns + 1));
        pages.put(what, page);
        root.put(book, pages);
        bearer.getPersistentData().put(ROOT, root);
        if (turns == TURNS) return;

        boolean complete = turns + 1 == TURNS;
        if (complete) {
            makeRoom(bearer, pages);
            bearer.heal(bearer.getMaxHealth() * HEAL);
        }
        AdaptabilityWatch.turn(bearer, complete);
        MutableComponent news = Component.literal(complete ? "✦ Adaptação completa: " : "✦ A roda girou: ").append(name);
        if (!complete) news.append(" (" + (turns + 1) + " de " + TURNS + ")");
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
