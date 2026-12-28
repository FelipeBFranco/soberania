package io.github.felipebfranco.soberania.bridge.adaptability;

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
        double life = bearer.getMaxHealth(), magicules = value(TensuraAttributes.MAX_MAGICULE), energy = EnergyHelper.getBaseMaxEP(bearer);
        double base = bearer.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE);

        Mob spawned = creature(EntityType.ZOMBIE, MobSpawnType.SPAWNER);
        double part = Absorption.worthOf(spawned);
        kill(spawned, level.damageSources().playerAttack(bearer));
        check("zumbi de gerador vale menos que um solto (vale " + part + ")", () -> part < 1 && near(bearer.getMaxHealth(), life + 20 * 0.75 * part));

        Mob zombie = creature(EntityType.ZOMBIE, MobSpawnType.NATURAL);
        double hisMagicules = zombie.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE);
        kill(zombie, level.damageSources().playerAttack(bearer));
        check("zumbi solto completa os 75% da vida: +15", () -> near(bearer.getMaxHealth(), life + 15));
        check("e soma magícula máxima", () -> hisMagicules > 0 && value(TensuraAttributes.MAX_MAGICULE) > magicules);
        check("o absorvido conta como EP do jogador para evoluir", () -> EnergyHelper.getBaseMaxEP(bearer) >= energy + absorbed(TensuraAttributes.MAX_MAGICULE));
        check("e não foi escrito no número do próprio jogador além do que o Tensura dá", () -> bearer.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE) - base < hisMagicules);
        double after = EnergyHelper.getBaseMaxEP(bearer);
        EnergyHelper.setBaseMaxEP(bearer, after);
        check("ler e escrever o EP não duplica o absorvido", () -> near(EnergyHelper.getBaseMaxEP(bearer), after));

        kill(creature(EntityType.ZOMBIE, MobSpawnType.NATURAL), level.damageSources().playerAttack(bearer));
        check("o segundo zumbi não soma vida de novo", () -> near(bearer.getMaxHealth(), life + 15));

        skill.setMastery(skill.getMaxMastery());
        kill(creature(EntityType.ZOMBIE, MobSpawnType.NATURAL), level.damageSources().playerAttack(bearer));
        check("dominada, um zumbi completa os 125%: +25", () -> AdaptabilityWatch.isMastered(bearer) && near(bearer.getMaxHealth(), life + 25));
        skill.setMastery(0);

        double before = bearer.getMaxHealth();
        Mob skeleton = creature(EntityType.SKELETON, MobSpawnType.NATURAL);
        Arrow arrow = new Arrow(level, bearer, new ItemStack(Items.ARROW), null);
        extras.add(arrow);
        kill(skeleton, level.damageSources().arrow(arrow, bearer));
        check("morte por flecha conta para quem atirou", () -> near(bearer.getMaxHealth(), before + 15));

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
