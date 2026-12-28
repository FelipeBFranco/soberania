package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

/** The blow that is each companion's own. The Okami is not here: its swords are in {@link Guardian}. */
public enum Strike {
    /** Lycanroc: stones burst out of the ground in a line up to the target and throw up who is around it. */
    STONES("pedras", 10, 7, 9, 1, 0, SoundEvents.DEEPSLATE_BREAK) {
        @Override
        void land(Companion pet, LivingEntity target, int pulse) {
            ServerLevel level = (ServerLevel) pet.level();
            Vec3 from = pet.position(), way = target.position().subtract(from);
            ParticleOptions stone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
            ParticleOptions pillar = new BlockParticleOption(ParticleTypes.DUST_PILLAR, Blocks.STONE.defaultBlockState());
            int steps = Mth.clamp((int) way.length(), 2, 10);
            for (int i = 1; i <= steps; i++) {
                Vec3 at = from.add(way.scale((double) i / steps));
                level.sendParticles(stone, at.x, at.y + 0.4, at.z, 14, 0.2, 0.5, 0.2, 0.15);
                level.sendParticles(pillar, at.x, at.y + 0.1, at.z, 24, 0.3, 0.05, 0.3, 0.4);
            }
            level.sendParticles(pillar, target.getX(), target.getY() + 0.1, target.getZ(), 90, 0.9, 0.05, 0.9, 0.7);
            level.sendParticles(stone, target.getX(), target.getY() + 0.8, target.getZ(), 60, 0.9, 0.9, 0.9, 0.2);
            for (LivingEntity each : pet.foesAround(target.position(), 2.5, target)) {
                if (hit(pet, each, 1)) each.push(0, 0.45, 0);
            }
        }
    },
    /** Arcanine: a breath of fire over everybody in front of it. */
    BREATH("fogo", 8, 8, 9, 4, 4, SoundEvents.BLAZE_SHOOT) {
        @Override
        void land(Companion pet, LivingEntity target, int pulse) {
            ServerLevel level = (ServerLevel) pet.level();
            Vec3 mouth = pet.mouth(), way = target.getBoundingBox().getCenter().subtract(mouth).normalize();
            for (int i = 0; i < 36; i++) {
                Vec3 to = way.add(pet.getRandom().nextGaussian() * 0.17, pet.getRandom().nextGaussian() * 0.12, pet.getRandom().nextGaussian() * 0.17);
                // With a count of 0 the game takes the spread as a speed.
                level.sendParticles(ParticleTypes.FLAME, mouth.x, mouth.y, mouth.z, 0, to.x, to.y, to.z, 0.7 + pet.getRandom().nextDouble() * 0.35);
            }
            for (LivingEntity each : pet.foesAround(pet.position(), reach + 1, target)) {
                if (each != target && each.getBoundingBox().getCenter().subtract(mouth).normalize().dot(way) < 0.8) continue;
                if (hit(pet, each, 0.25F)) each.igniteForSeconds(6);
            }
        }
    },
    /** Ninetales: nine blue flames, one from each tail, shared out among the nearest foes. */
    NINE("fogo_azul", 14, 8, 10, 9, 2, SoundEvents.FIRECHARGE_USE) {
        @Override
        void land(Companion pet, LivingEntity target, int pulse) {
            List<LivingEntity> foes = pet.foesAround(pet.position(), reach, target);
            foes.sort(Comparator.comparingDouble(each -> each == target ? -1 : each.distanceToSqr(pet)));
            if (foes.isEmpty()) return;
            LivingEntity foe = foes.get(pulse % Math.min(3, foes.size()));
            // The tails open like a fan behind and above it.
            double turn = Math.toRadians(pet.yBodyRot), fan = (pulse - 4) * 0.32, side = Math.sin(fan) * 1.3;
            Vec3 tail = pet.position().add(Math.sin(turn) * 0.9 + Math.cos(turn) * side, 1.5 + Math.cos(fan) * 0.9, -Math.cos(turn) * 0.9 + Math.sin(turn) * side);
            line(pet, tail, foe.getBoundingBox().getCenter(), ParticleTypes.SOUL_FIRE_FLAME, 0.35);
            if (hit(pet, foe, 1F / 9)) foe.igniteForSeconds(4);
        }
    },
    /** Espeon: a ray from the gem that no armor stops and that leaves the mind slow. */
    RAY("psiquico", 16, 6, 12, 1, 0, SoundEvents.ILLUSIONER_CAST_SPELL) {
        @Override
        void land(Companion pet, LivingEntity target, int pulse) {
            Vec3 gem = pet.mouth().add(0, 0.25, 0), heart = target.getBoundingBox().getCenter();
            line(pet, gem, heart, new DustParticleOptions(new Vector3f(0.85F, 0.35F, 0.95F), 1.4F), 0.2);
            ((ServerLevel) pet.level()).sendParticles(ParticleTypes.WITCH, heart.x, heart.y, heart.z, 25, 0.4, 0.5, 0.4, 0.1);
            if (!hit(pet, target, 1)) return;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), pet);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), pet);
        }
    },
    /** Umbreon: the rings shine like the moon; it hurts and weakens the foes around and heals itself and its owner. */
    MOON("luar", 5, 10, 10, 1, 0, SoundEvents.AMETHYST_BLOCK_RESONATE) {
        @Override
        void land(Companion pet, LivingEntity target, int pulse) {
            ServerLevel level = (ServerLevel) pet.level();
            for (int i = 0; i < 48; i++) {
                double turn = Math.PI * i / 24;
                level.sendParticles(ParticleTypes.END_ROD, pet.getX(), pet.getY() + 0.4, pet.getZ(), 0, Math.cos(turn), 0.05, Math.sin(turn), 0.45);
            }
            for (LivingEntity each : pet.foesAround(pet.position(), reach + 1, target)) {
                if (hit(pet, each, 1)) each.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1), pet);
            }
            pet.heal(pet.getMaxHealth() * 0.12F);
            LivingEntity owner = pet.getOwner();
            if (owner != null && owner.isAlive() && owner.distanceToSqr(pet) < 100) {
                owner.heal(Math.min(8, owner.getMaxHealth() * 0.1F));
                level.sendParticles(ParticleTypes.END_ROD, owner.getX(), owner.getY() + 1, owner.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
            }
        }
    },
    /** Litten: spits a ball of burning fur that bursts on the target. */
    BALL("brasa", 13, 4, 10, 1, 0, SoundEvents.FIRECHARGE_USE) {
        @Override
        void land(Companion pet, LivingEntity target, int pulse) {
            Vec3 heart = target.getBoundingBox().getCenter();
            line(pet, pet.mouth(), heart, ParticleTypes.FLAME, 0.25);
            ServerLevel level = (ServerLevel) pet.level();
            level.sendParticles(ParticleTypes.FLAME, heart.x, heart.y, heart.z, 40, 0.3, 0.3, 0.3, 0.12);
            level.sendParticles(ParticleTypes.LAVA, heart.x, heart.y, heart.z, 8, 0.3, 0.3, 0.3, 0);
            for (LivingEntity each : pet.foesAround(target.position(), 2, target)) {
                if (hit(pet, each, each == target ? 1 : 0.5F)) each.igniteForSeconds(5);
            }
        }
    };

    private final ResourceKey<net.minecraft.world.damagesource.DamageType> kind;
    /** Blocks. */
    final double reach;
    /** Seconds to recharge. */
    final int recharge;
    /** Ticks from the start of the pose to the first blow, how many blows there are and the ticks between them. */
    final int windup, pulses, gap;
    private final SoundEvent sound;

    Strike(String kind, double reach, int recharge, int windup, int pulses, int gap, SoundEvent sound) {
        this.kind = ResourceKey.create(Registries.DAMAGE_TYPE, SoberaniaCompanheiros.id("companheiro_" + kind));
        this.reach = reach;
        this.recharge = recharge;
        this.windup = windup;
        this.pulses = pulses;
        this.gap = gap;
        this.sound = sound;
    }

    /** Null for the Okami. */
    static Strike of(Species species) {
        return switch (species) {
            case LYCANROC -> STONES;
            case ARCANINE -> BREATH;
            case NINETALES -> NINE;
            case ESPEON -> RAY;
            case UMBREON -> MOON;
            case LITTEN -> BALL;
            case OKAMI -> null;
        };
    }

    abstract void land(Companion pet, LivingEntity target, int pulse);

    final void sound(Companion pet) {
        pet.playSound(sound, 0.9F, 0.9F + pet.getRandom().nextFloat() * 0.2F);
    }

    /** part is how much of the whole blow this one is worth. */
    final boolean hit(Companion pet, LivingEntity foe, float part) {
        DamageSource source = new DamageSource(pet.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(kind), pet);
        // The bite may have come just before; the blow is not lost because of it.
        foe.invulnerableTime = 0;
        return foe.hurt(source, pet.blow() * part);
    }

    private static void line(Companion pet, Vec3 from, Vec3 to, ParticleOptions what, double step) {
        ServerLevel level = (ServerLevel) pet.level();
        Vec3 way = to.subtract(from);
        int count = Mth.clamp((int) (way.length() / step), 1, 80);
        for (int i = 0; i <= count; i++) {
            Vec3 at = from.add(way.scale((double) i / count));
            level.sendParticles(what, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
        }
    }
}
