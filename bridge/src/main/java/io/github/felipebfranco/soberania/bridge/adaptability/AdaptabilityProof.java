package io.github.felipebfranco.soberania.bridge.adaptability;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.compat.AdaptabilityWatch;
import io.github.felipebfranco.soberania.bridge.compat.Adaptation;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForgeMod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Tries the rules in the real world, in one tick, and leaves the player as it was. Abilities learned on the way stay. */
final class AdaptabilityProof {
    /** Light enough for the bearer to live through, and for Tensura not to count it towards a resistance. */
    private static final float BLOW = 10;

    private final ServerPlayer bearer;
    private final ServerLevel level;
    private final List<Entity> extras = new ArrayList<>();
    private final List<Component> lines = new ArrayList<>();
    private int failed;

    private AdaptabilityProof(ServerPlayer bearer) {
        this.bearer = bearer;
        this.level = bearer.serverLevel();
    }

    static List<Component> run(ServerPlayer bearer) {
        // Giving life back to a dead player would leave it unable to come back.
        if (!bearer.isAlive()) return List.of(Component.literal("O jogador está morto. Tente de novo depois que ele renascer."));
        ManasSkillInstance skill = AdaptabilityWatch.skillOf(bearer);
        if (skill == null || !skill.isToggled()) return List.of(Component.literal("O jogador precisa da Adaptabilidade, ligada."));
        AdaptabilityProof proof = new AdaptabilityProof(bearer);
        CompoundTag learned = Adaptation.learned(bearer);
        CompoundTag absorbed = Absorption.read(bearer);
        double mastery = skill.getMastery();
        float health = bearer.getHealth();
        try {
            Absorption.forget(bearer);
            Adaptation.forget(bearer);
            Surroundings.onLearned(bearer);
            // The game itself lets nothing hurt whoever has just come in, or just changed worlds.
            if (!proof.hurts(proof.level.damageSources().generic())) {
                return List.of(Component.literal("Nada fere o jogador agora: ele acabou de entrar ou de trocar de dimensão. Tente de novo em alguns segundos."));
            }
            proof.memory();
            proof.absorbs(skill);
            proof.places();
            proof.greatFoes();
            proof.room(skill);
        } catch (RuntimeException | LinkageError e) {
            SoberaniaBridge.LOG.warn("The proof of Adaptability stopped halfway", e);
            proof.check("a prova chegou ao fim (veja o registro do servidor)", () -> false);
        } finally {
            proof.extras.forEach(Entity::discard);
            skill.setMastery(mastery);
            Absorption.forget(bearer);
            if (!absorbed.isEmpty()) Absorption.write(bearer, absorbed);
            Absorption.apply(bearer);
            Adaptation.restore(bearer, learned);
            Surroundings.onLearned(bearer);
            if (bearer.isAlive()) bearer.setHealth(Math.min(health, bearer.getMaxHealth()));
        }
        proof.lines.add(Component.literal(proof.failed == 0 ? "PROVA: tudo certo, " + proof.lines.size() + " regras." : "PROVA: " + proof.failed + " de " + proof.lines.size() + " FALHARAM."));
        return proof.lines;
    }

    private void memory() {
        // As the versions before this one saved it: with the time of the last lesson, long gone.
        CompoundTag page = new CompoundTag();
        page.putInt("giros", Lessons.TURNS);
        page.putLong("quando", -1_000_000);
        CompoundTag attacks = new CompoundTag();
        attacks.put("minecraft:mob_attack/minecraft:zombie", page);
        CompoundTag root = new CompoundTag();
        root.put("ataques", attacks);
        Adaptation.restore(bearer, root);
        Mob zombie = creature(EntityType.ZOMBIE, MobSpawnType.NATURAL);
        check("adaptação gravada por versão antiga, de muito tempo atrás, ainda anula o golpe", () -> !hurts(level.damageSources().mobAttack(zombie)));
        check("golpe de outra criatura ainda fere", () -> hurts(level.damageSources().mobAttack(creature(EntityType.HUSK, MobSpawnType.NATURAL))));
        Adaptation.forget(bearer);
        check("sem a adaptação, o mesmo golpe fere", () -> hurts(level.damageSources().mobAttack(zombie)));
        Adaptation.forget(bearer);
    }

    private void absorbs(ManasSkillInstance skill) {
        skill.setMastery(0);
        double common = BridgeConfig.ABSORB_COMMON.get() / 100D;
        double life = bearer.getMaxHealth(), magicules = value(TensuraAttributes.MAX_MAGICULE), energy = EnergyHelper.getBaseMaxEP(bearer);
        double base = bearer.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE);

        Mob spawned = creature(EntityType.ZOMBIE, MobSpawnType.SPAWNER);
        double part = Absorption.worthOf(spawned);
        kill(spawned, level.damageSources().playerAttack(bearer));
        check("zumbi de gerador vale menos que um solto (vale " + part + ")", () -> part < 1 && near(bearer.getMaxHealth(), life + 20 * common * part));

        Mob zombie = creature(EntityType.ZOMBIE, MobSpawnType.NATURAL);
        double hisMagicules = zombie.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE);
        kill(zombie, level.damageSources().playerAttack(bearer));
        check("zumbi solto, criatura comum, completa os " + BridgeConfig.ABSORB_COMMON.get() + "% da vida: +" + 20 * common, () -> near(bearer.getMaxHealth(), life + 20 * common));
        check("e soma magícula máxima", () -> hisMagicules > 0 && value(TensuraAttributes.MAX_MAGICULE) > magicules);
        check("o absorvido conta como EP do jogador para evoluir", () -> counts(TensuraAttributes.MAX_MAGICULE) > 0 && EnergyHelper.getBaseMaxEP(bearer) >= energy + counts(TensuraAttributes.MAX_MAGICULE));
        check("e não foi escrito no número do próprio jogador além do que o Tensura dá", () -> bearer.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE) - base < hisMagicules);
        double after = EnergyHelper.getBaseMaxEP(bearer);
        EnergyHelper.setBaseMaxEP(bearer, after);
        check("ler e escrever o EP não duplica o absorvido", () -> near(EnergyHelper.getBaseMaxEP(bearer), after));

        kill(creature(EntityType.ZOMBIE, MobSpawnType.NATURAL), level.damageSources().playerAttack(bearer));
        check("o segundo zumbi não soma vida de novo", () -> near(bearer.getMaxHealth(), life + 20 * common));

        skill.setMastery(skill.getMaxMastery());
        kill(creature(EntityType.ZOMBIE, MobSpawnType.NATURAL), level.damageSources().playerAttack(bearer));
        check("dominada, o zumbi rende dois terços a mais", () -> AdaptabilityWatch.isMastered(bearer) && near(bearer.getMaxHealth(), life + 20 * common * AbsorbRules.MASTERED));
        skill.setMastery(0);

        double before = bearer.getMaxHealth();
        Mob skeleton = creature(EntityType.SKELETON, MobSpawnType.NATURAL);
        Arrow arrow = new Arrow(level, bearer, new ItemStack(Items.ARROW), null);
        extras.add(arrow);
        kill(skeleton, level.damageSources().arrow(arrow, bearer));
        check("morte por flecha conta para quem atirou", () -> near(bearer.getMaxHealth(), before + 20 * common));

        double calm = bearer.getMaxHealth();
        kill(creature(EntityType.SPIDER, MobSpawnType.MOB_SUMMONED), level.damageSources().playerAttack(bearer));
        check("criatura invocada não dá nada", () -> near(bearer.getMaxHealth(), calm));
        Wolf wolf = (Wolf) creature(EntityType.WOLF, MobSpawnType.NATURAL);
        wolf.tame(bearer);
        kill(wolf, level.damageSources().playerAttack(bearer));
        check("bicho domado não dá nada", () -> near(bearer.getMaxHealth(), calm));
        kill(creature(EntityType.HUSK, MobSpawnType.NATURAL), level.damageSources().generic());
        check("morte sem autor não dá nada", () -> near(bearer.getMaxHealth(), calm));
        check("velocidade e tamanho nunca são absorvidos", () -> absorbed(Attributes.MOVEMENT_SPEED) == 0 && absorbed(Attributes.SCALE) == 0);
    }

    /** Bosses and players: slower to learn, and never harmless. */
    private void greatFoes() {
        Mob boss = creature(EntityType.WITHER, MobSpawnType.NATURAL), zombie = creature(EntityType.ZOMBIE, MobSpawnType.NATURAL);
        DamageSource blow = level.damageSources().mobAttack(boss);
        int of = BridgeConfig.ADAPTATION_GREAT_TURNS.get();
        double most = BridgeConfig.ADAPTATION_GREAT_MOST.get() / 100D;
        String his = "minecraft:mob_attack/minecraft:wither";
        // The skill has a small reduction of its own, that grows with every blow up to a limit: reach it first, or it gets in the numbers.
        for (int i = 0; i < 40; i++) hit(blow);
        double whole = pain(blow, his, 0, of);
        check("golpe de chefe nunca visto dói inteiro (" + Math.round(whole * 100) / 100D + " de " + (int) BLOW + ")", () -> whole > 0);
        check("na metade dos giros, tira a metade da redução", () -> close(pain(blow, his, of / 2, of), whole * (1 - most / 2)));
        double last = pain(blow, his, of, of);
        check("aprendido por inteiro, ainda dói " + Math.round(100 * last / whole) + "%", () -> close(last, whole * (1 - most)));
        check("aprendido por inteiro numa versão antiga, vale o mesmo", () -> close(pain(blow, his, Lessons.TURNS, 0), whole * (1 - most)));
        check("golpe de zumbi aprendido não fere", () -> near(pain(level.damageSources().mobAttack(zombie), "minecraft:mob_attack/minecraft:zombie", Lessons.TURNS, 0), 0));
        learned(his, of, of);
        double least = whole;
        for (int i = 0; i < 60; i++) least = Math.min(least, hit(blow));
        double worst = least;
        check("depois de 60 golpes seguidos, o chefe ainda dói " + Math.round(100 * worst / whole) + "%", () -> worst > 0);
        Adaptation.forget(bearer);
    }

    private double pain(DamageSource source, String attack, int turns, int of) {
        // Some blows are critical: the smallest of a few is the plain one. Within one tick only the first of them can teach.
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 12; i++) {
            learned(attack, turns, of);
            least = Math.min(least, hit(source));
        }
        return least;
    }

    private static boolean close(double one, double other) {
        return Math.abs(one - other) < 0.02 * Math.max(0.1, other);
    }

    private void learned(String attack, int turns, int of) {
        CompoundTag page = new CompoundTag();
        page.putInt("giros", turns);
        if (of > 0) page.putInt("de", of);
        CompoundTag attacks = new CompoundTag();
        if (turns > 0) attacks.put(attack, page);
        CompoundTag root = new CompoundTag();
        root.put("ataques", attacks);
        Adaptation.restore(bearer, root);
    }

    private double hit(DamageSource source) {
        bearer.setHealth(bearer.getMaxHealth());
        bearer.setAbsorptionAmount(0);
        bearer.invulnerableTime = 0;
        bearer.hurt(source, BLOW);
        double lost = bearer.getMaxHealth() - bearer.getHealth();
        bearer.setHealth(bearer.getMaxHealth());
        bearer.invulnerableTime = 0;
        return lost;
    }

    /** Whoever absorbed the whole world with an older version: nothing is erased, and the body holds only its part. */
    private void room(ManasSkillInstance skill) {
        List<AbsorbRules.Room> rooms = AbsorbRules.rooms(BridgeConfig.ABSORB_ROOMS.get());
        if (rooms.isEmpty()) return;
        skill.setMastery(0);
        Absorption.forget(bearer);
        double ownAura = bearer.getAttributeBaseValue(TensuraAttributes.MAX_AURA), ownMagicules = bearer.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE);
        double life = bearer.getMaxHealth(), attack = value(Attributes.ATTACK_DAMAGE);
        try {
            CompoundTag totals = new CompoundTag();
            totals.putDouble("minecraft:generic.max_health", 9740);
            totals.putDouble("minecraft:generic.attack_damage", 1357);
            totals.putDouble("tensura:max_magicule", 5_000_000);
            totals.putDouble("tensura:chant_speed", 750_000);
            totals.putDouble("tensura:multilayer_barrier", 750_000);
            CompoundTag root = new CompoundTag();
            root.put("atributos", totals);
            Absorption.write(bearer, root);
            for (AbsorbRules.Room room : rooms) {
                bearer.getAttribute(TensuraAttributes.MAX_AURA).setBaseValue(Math.max(10, room.energy() / 2));
                bearer.getAttribute(TensuraAttributes.MAX_MAGICULE).setBaseValue(Math.max(10, room.energy() / 2));
                skill.setMastery(0);
                Absorption.apply(bearer);
                check("com " + Absorption.number(room.energy()) + " de EP próprio: +" + Absorption.number(counts(Attributes.MAX_HEALTH)) + " de vida, +" + Absorption.number(counts(Attributes.ATTACK_DAMAGE)) + " de ataque",
                    () -> near(bearer.getMaxHealth(), life + room.life()) && near(value(Attributes.ATTACK_DAMAGE), attack + room.attack()));
                check("e a magícula absorvida conta no máximo o tanto da própria", () -> near(counts(TensuraAttributes.MAX_MAGICULE), Math.max(10, room.energy() / 2) * Math.max(1, BridgeConfig.ABSORB_ENERGY_ROOM.get())));
                skill.setMastery(skill.getMaxMastery());
                Absorption.apply(bearer);
                check("dominada, um quarto a mais", () -> near(counts(Attributes.MAX_HEALTH), room.life() * AbsorbRules.ROOM_MASTERED));
            }
            check("conjuração e barreira absorvidas antes deixam de valer", () -> counts(TensuraAttributes.CHANT_SPEED) == 0 && counts(TensuraAttributes.MULTILAYER_BARRIER) == 0);
            check("e nada do que estava guardado se apagou", () -> near(absorbed(Attributes.MAX_HEALTH), 9740) && absorbed(TensuraAttributes.CHANT_SPEED) == 750_000);
        } finally {
            bearer.getAttribute(TensuraAttributes.MAX_AURA).setBaseValue(ownAura);
            bearer.getAttribute(TensuraAttributes.MAX_MAGICULE).setBaseValue(ownMagicules);
            skill.setMastery(0);
            Absorption.forget(bearer);
        }
    }

    private void places() {
        check("sem adaptação, nada muda no corpo", () -> !Surroundings.isAdapted(bearer, Place.LAVA) && value(NeoForgeMod.SWIM_SPEED) <= bearer.getAttributeBaseValue(NeoForgeMod.SWIM_SPEED) + 1e-6);
        double swim = value(NeoForgeMod.SWIM_SPEED);
        Adaptation.feel(bearer, Place.WATER, 1, 0);
        check("um giro na água: 25 pontos a mais no nado", () -> near(value(NeoForgeMod.SWIM_SPEED), swim + 0.25));
        for (Place place : Place.values()) Adaptation.feel(bearer, place, Lessons.TURNS, 0);
        check("água completa: 100 pontos a mais no nado", () -> near(value(NeoForgeMod.SWIM_SPEED), swim + 1));
        check("fogo completo: nem lava nem fogo acendem o jogador", () -> {
            bearer.clearFire();
            bearer.igniteForSeconds(5);
            bearer.lavaHurt();
            return bearer.getRemainingFireTicks() <= 0;
        });
        check("fogo completo: dano de lava é nulo", () -> !hurts(level.damageSources().lava()));
        check("frio completo: não congela", () -> !bearer.canFreeze());
        check("teia não prende", () -> Surroundings.slipsThrough(bearer, Blocks.COBWEB.defaultBlockState()));
        check("neve fofa não prende", () -> Surroundings.slipsThrough(bearer, Blocks.POWDER_SNOW.defaultBlockState()));
        check("dano do vazio, fora do vazio, continua valendo", () -> !Surroundings.isSafeFromVoid(bearer));
        check("outro ser não fica adaptado", () -> !Surroundings.isAdapted(creature(EntityType.COW, MobSpawnType.NATURAL), Place.LAVA));
        lines.add(Component.literal("info: voo do vazio " + Surroundings.describeFlight(bearer)));
    }

    private Mob creature(EntityType<? extends Mob> type, MobSpawnType how) {
        Mob mob = type.create(level);
        BlockPos at = bearer.blockPosition().above(20);
        mob.moveTo(at, 0, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), how, null);
        if (mob.isBaby()) mob.setBaby(false);
        mob.setNoAi(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        level.addFreshEntity(mob);
        extras.add(mob);
        return mob;
    }

    private static void kill(LivingEntity victim, DamageSource source) {
        victim.invulnerableTime = 0;
        victim.hurt(source, 1000);
    }

    private boolean hurts(DamageSource source) {
        bearer.setHealth(bearer.getMaxHealth());
        bearer.invulnerableTime = 0;
        bearer.hurt(source, bearer.getMaxHealth() / 2);
        boolean hurt = bearer.getHealth() < bearer.getMaxHealth();
        bearer.setHealth(bearer.getMaxHealth());
        bearer.invulnerableTime = 0;
        return hurt;
    }

    private double value(Holder<Attribute> attribute) {
        return bearer.getAttributeValue(attribute);
    }

    /** What the body feels now, and not all that is kept. */
    private double counts(Holder<Attribute> attribute) {
        return Absorption.absorbed(bearer, attribute);
    }

    private double absorbed(Holder<Attribute> attribute) {
        return Absorption.read(bearer).getCompound("atributos").getDouble(Absorption.id(attribute));
    }

    private static boolean near(double one, double other) {
        return Math.abs(one - other) < 0.01 * Math.max(1, Math.abs(other) * 0.001);
    }

    private void check(String rule, BooleanSupplier holds) {
        boolean right = holds.getAsBoolean();
        if (!right) failed++;
        lines.add(Component.literal((right ? "certo: " : "FALHOU: ") + rule));
    }
}
