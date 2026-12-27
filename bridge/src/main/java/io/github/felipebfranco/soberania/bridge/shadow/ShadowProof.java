package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Tries every rule of the fight in the real world, in one tick, with creatures that come and go in it. For the console. */
final class ShadowProof {
    private final ServerPlayer bearer;
    private final UUID id;
    private final ServerLevel level;
    private final DamageSources harm;
    private final List<Entity> extras = new ArrayList<>();
    private final List<String> lines = new ArrayList<>();
    private int failed;

    private ShadowProof(ServerPlayer bearer) {
        this.bearer = bearer;
        this.id = bearer.getUUID();
        this.level = bearer.serverLevel();
        this.harm = level.damageSources();
    }

    /** One line for each rule, and how many did not hold in the last one. */
    static List<String> run(ServerPlayer bearer) {
        List<RaisedShadow> out = Legions.ready(bearer);
        if (out.size() < 2) return List.of("Preciso de duas sombras em campo, já de pé. Use invocar e espere dois segundos.");
        ShadowProof proof = new ShadowProof(bearer);
        float health = bearer.getHealth();
        Legions.makePeace(bearer);
        try {
            proof.inPeace(out.get(0).mob, out.get(1).mob);
            proof.withFriends(out.get(0).mob);
            proof.atWar(out);
        } catch (RuntimeException | LinkageError e) {
            SoberaniaBridge.LOG.warn("The proof of the shadows stopped halfway", e);
            proof.check("a prova chegou ao fim (veja o registro do servidor)", () -> false);
        } finally {
            ShadowTies.stopActing();
            proof.extras.forEach(Entity::discard);
            Legions.makePeace(bearer);
            if (bearer.isAlive()) bearer.setHealth(health);
        }
        proof.lines.add(proof.failed == 0 ? "PROVA: tudo certo, " + proof.lines.size() + " regras." : "PROVA: " + proof.failed + " de " + proof.lines.size() + " FALHARAM.");
        return proof.lines;
    }

    private void inPeace(Mob one, Mob two) {
        Mob cow = dummy(EntityType.COW);
        check("sombra não fere sombra, corpo a corpo", () -> !hit(harm.mobAttack(one), two));
        check("sombra não fere sombra, flecha", () -> !hit(harm.arrow(arrowOf(one), one), two));
        check("sombra não fere sombra, magia", () -> !hit(harm.indirectMagic(one, one), two));
        check("sombra não mira sombra", () -> !aims(one, two));
        check("sombra não fere o portador", () -> !hit(harm.mobAttack(one), bearer));
        check("portador não fere a própria sombra", () -> !hit(harm.playerAttack(bearer), one));
        check("sombra não fere quem está quieto", () -> !hit(harm.mobAttack(one), cow));
        check("sombra não mira quem está quieto", () -> !aims(one, cow));
        check("para a sombra, quem está quieto é intocável (cabeças do Wither, raiva do Warden, golpes em área)", () -> one.isAlliedTo(cow));
        check("explosão de sombra não fere sombra, portador nem quem está quieto", () -> {
            float before = two.getHealth() + cow.getHealth() + bearer.getHealth();
            cow.moveTo(two.position());
            level.explode(one, two.getX(), two.getY() + 0.5, two.getZ(), 2, Level.ExplosionInteraction.MOB);
            return two.getHealth() + cow.getHealth() + bearer.getHealth() >= before;
        });
        check("veneno de sombra não pega em quem está quieto", () -> {
            cow.addEffect(new MobEffectInstance(MobEffects.POISON, 100), one);
            return !cow.hasEffect(MobEffects.POISON);
        });
        check("dano sem dono, na vez da sombra, não fere quem está quieto", () -> {
            ShadowTies.startActing(one);
            boolean hurt = hit(harm.magic(), cow);
            ShadowTies.stopActing();
            return !hurt;
        });
        check("sombra não traz ajudante", () -> {
            Vex helper = vexOf(one);
            return !level.addFreshEntity(helper);
        });
        check("sombra sem inimigo não atira", () -> !level.addFreshEntity(arrowOf(one)));
        check("nada disso fez inimigos", () -> !Legions.hasFoes(id));
    }

    private void withFriends(Mob one) {
        Mob ally = dummy(EntityType.ZOMBIE);
        ShadowTies.pretend(ally);
        check("sombra não fere aliado", () -> !hit(harm.mobAttack(one), ally));
        check("aliado não fere sombra", () -> !hit(harm.mobAttack(ally), one));
        check("aliado não mira sombra", () -> !aims(ally, one));
        check("portador fere o aliado sem querer: não vira inimigo", () -> {
            hit(harm.playerAttack(bearer), ally);
            return !Legions.isFoe(id, ally);
        });
        check("aliado fere o portador sem querer: não vira inimigo", () -> {
            hit(harm.mobAttack(ally), bearer);
            return !Legions.isFoe(id, ally);
        });
        Vex servant = vexOf(ally);
        check("criatura do aliado também é amiga", () -> {
            hit(harm.playerAttack(bearer), servant);
            return !Legions.isFoe(id, servant) && !hit(harm.mobAttack(one), servant) && !hit(harm.mobAttack(servant), one);
        });
        Wolf pet = (Wolf) dummy(EntityType.WOLF);
        pet.setTame(true, false);
        pet.setOwnerUUID(id);
        check("animal do portador é amigo, mesmo ferido sem querer", () -> {
            hit(harm.playerAttack(bearer), pet);
            return !Legions.isFoe(id, pet) && !hit(harm.mobAttack(one), pet);
        });
    }

    private void atWar(List<RaisedShadow> out) {
        Mob one = out.get(0).mob;
        Mob zombie = dummy(EntityType.ZOMBIE), cow = dummy(EntityType.COW);
        if (!hit(harm.mobAttack(zombie), bearer)) {
            lines.add("(o portador não pode ser ferido: ponha em sobrevivência e fora do pacífico para provar o resto)");
        } else {
            check("quem fere o portador vira inimigo na hora", () -> Legions.isFoe(id, zombie));
            check("todas as sombras miram nele na hora", () -> out.stream().allMatch(raised -> raised.foe == zombie));
            check("a sombra fere o inimigo", () -> hit(harm.mobAttack(one), zombie));
            check("e continua sem ferir quem está quieto", () -> !hit(harm.mobAttack(one), cow));
            Legions.makePeace(bearer);
            Mob archer = dummy(EntityType.SKELETON);
            hit(harm.arrow(arrowOf(archer), archer), bearer);
            check("flecha no portador: o arqueiro vira inimigo", () -> Legions.isFoe(id, archer));
            Mob witch = dummy(EntityType.WITCH);
            hit(harm.indirectMagic(witch, witch), bearer);
            check("magia no portador: quem lançou vira inimigo", () -> Legions.isFoe(id, witch));
            Mob evoker = dummy(EntityType.EVOKER);
            Vex sent = vexOf(evoker);
            hit(harm.mobAttack(sent), bearer);
            check("invocação de outro no portador: ela e quem invocou viram inimigos", () -> Legions.isFoe(id, sent) && Legions.isFoe(id, evoker));
            Legions.makePeace(bearer);
            reaps("quem a sombra mata sozinha entra na coleção, corpo a corpo", dummy(EntityType.HUSK), harm.mobAttack(one));
            reaps("e de longe também", dummy(EntityType.STRAY), harm.arrow(arrowOf(one), one));
        }
        Legions.makePeace(bearer);
        Mob pig = dummy(EntityType.PIG), sheep = dummy(EntityType.SHEEP);
        hit(harm.playerAttack(bearer), pig);
        check("quem o portador fere vira inimigo na hora", () -> Legions.isFoe(id, pig) && out.stream().allMatch(raised -> raised.foe == pig));
        hit(harm.arrow(arrowOf(bearer), bearer), sheep);
        check("e quem ele fere de longe também", () -> Legions.isFoe(id, sheep));
        check("só eles, e mais ninguém", () -> !Legions.isFoe(id, cow) && !hit(harm.mobAttack(one), cow));
    }

    /** The bearer never touches it. It stays in the collection afterwards. */
    private void reaps(String rule, Mob prey, DamageSource blow) {
        if (Legions.knows(bearer, prey)) {
            lines.add("(já está na coleção, não dá para provar: " + rule + ")");
            return;
        }
        hit(harm.mobAttack(prey), bearer);
        prey.setHealth(0.5F);
        check(rule, () -> hit(blow, prey) && prey.isDeadOrDying() && Legions.knows(bearer, prey));
    }

    private void check(String rule, BooleanSupplier holds) {
        boolean held = holds.getAsBoolean();
        if (!held) failed++;
        lines.add((held ? "ok      " : "FALHOU  ") + rule);
    }

    private static boolean hit(DamageSource source, LivingEntity victim) {
        victim.invulnerableTime = 0;
        return victim.hurt(source, 1);
    }

    private static boolean aims(Mob one, LivingEntity other) {
        one.setTarget(other);
        boolean aims = one.getTarget() == other;
        if (aims) one.setTarget(null);
        return aims;
    }

    private Mob dummy(EntityType<? extends Mob> type) {
        Mob mob = type.create(level);
        return place(mob);
    }

    private <T extends Mob> T place(T mob) {
        mob.moveTo(bearer.getX() + 2, bearer.getY(), bearer.getZ(), 0, 0);
        mob.setNoAi(true);
        mob.setSilent(true);
        if (mob.getAttribute(Attributes.MAX_HEALTH) != null) mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        mob.setHealth(mob.getMaxHealth());
        extras.add(mob);
        return mob;
    }

    private Vex vexOf(Mob owner) {
        Vex vex = place(new Vex(EntityType.VEX, level));
        vex.setOwner(owner);
        return vex;
    }

    private Arrow arrowOf(LivingEntity archer) {
        Arrow arrow = new Arrow(level, archer, new ItemStack(Items.ARROW), null);
        extras.add(arrow);
        return arrow;
    }
}
