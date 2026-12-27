package io.github.felipebfranco.soberania.bridge.capital.barrier;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import io.github.manasmods.tensura.entity.template.subclass.ILivingPartEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

/** Reads from a creature of any mod what {@link MalignRule} needs to know. */
public final class BarrierJudge {
    static final TagKey<EntityType<?>> BURNS = tag("barreira_vaporiza");
    static final TagKey<EntityType<?>> IGNORES = tag("barreira_ignora");

    /** On a shot fired by somebody evil. */
    private static final String HOSTILE = "soberania_disparo_maligno";

    private record Creature(LivingEntity body) implements MalignRule.Suspect {
        @Override
        public boolean isPlayer() {
            return body instanceof Player;
        }

        @Override
        public boolean isOurs() {
            return body instanceof SoberaniaNpc || body instanceof AbstractEntityCitizen || body.getType().is(IGNORES);
        }

        @Override
        public boolean isListed() {
            return body.getType().is(BURNS);
        }

        @Override
        public boolean isEnemy() {
            return body instanceof Enemy;
        }

        @Override
        public boolean isMonster() {
            return body.getType().getCategory() == MobCategory.MONSTER;
        }

        @Override
        public boolean isNeutral() {
            return body instanceof NeutralMob;
        }

        @Override
        public boolean isGuardian() {
            return body instanceof AbstractGolem || body instanceof AbstractVillager;
        }

        @Override
        public boolean isAttackingPeople() {
            LivingEntity target = body instanceof Mob mob ? mob.getTarget() : null;
            return target instanceof Player || target instanceof AbstractVillager || target instanceof AbstractEntityCitizen || target instanceof SoberaniaNpc;
        }

        @Override
        public boolean isOwned() {
            return Masters.leadToPlayer(body);
        }

        @Override
        public boolean isRidden() {
            return body.getControllingPassenger() instanceof Player || body.getRootVehicle() instanceof Player;
        }
    }

    private BarrierJudge() {}

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, name));
    }

    static boolean isCreature(Entity entity) {
        return entity instanceof LivingEntity && !(entity instanceof Player) && !(entity instanceof ArmorStand);
    }

    /** Something that flies, falls or lies on the ground on behalf of somebody. */
    static boolean isShot(Entity entity) {
        return !(entity instanceof LivingEntity)
            && (entity instanceof Projectile || entity instanceof TraceableEntity && !(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb));
    }

    /** Long creatures of Tensura are made of several, and all of them answer as the head. */
    public static LivingEntity whole(LivingEntity creature) {
        return ILivingPartEntity.checkForHead(creature);
    }

    static MalignRule.Verdict judge(LivingEntity creature, boolean comingIn) {
        return MalignRule.judge(new Creature(whole(creature)), comingIn);
    }

    public static boolean isHostileByNature(LivingEntity creature) {
        Creature who = new Creature(creature);
        return !who.isPlayer() && !who.isOurs() && MalignRule.isHostileByNature(who);
    }

    /** Before the creature exists there is only its type to go by. */
    static boolean isHostileType(EntityType<?> type) {
        return (type.getCategory() == MobCategory.MONSTER || type.is(BURNS)) && !type.is(IGNORES);
    }

    /**
     * Whoever is behind it is a danger to the city. What nobody sent, or a player did, goes through. The answer stays with the shot, since
     * whoever fired it may die, leave or be far away by the time it gets here, and a shot that lost its owner looks like nobody's.
     */
    static boolean isHostileShot(Entity shot) {
        if (!(((TraceableEntity) shot).getOwner() instanceof LivingEntity shooter)) return shot.getPersistentData().getBoolean(HOSTILE);
        boolean hostile = judge(shooter, true).malign;
        if (hostile) shot.getPersistentData().putBoolean(HOSTILE, true);
        // Sent back by a player, it is the player's.
        else shot.getPersistentData().remove(HOSTILE);
        return hostile;
    }
}
