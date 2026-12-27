package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;

/** What a power of the kingdom's metals leaves in the world for a moment. It touches no block and is never saved. */
public final class MetalEffect extends Entity {
    /** Each one and the ticks it lasts. */
    public enum Kind {
        /** Crystals out of the ground that hold somebody. */
        CRYSTALS;

        private static final Kind[] ALL = values();
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(MetalEffect.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(MetalEffect.class, EntityDataSerializers.INT);
    /** As wide as the one it is for, in blocks. */
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(MetalEffect.class, EntityDataSerializers.FLOAT);

    private static final ResourceLocation HELD = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "cristais");
    private static final List<Holder<Attribute>> STILL = List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED, Attributes.JUMP_STRENGTH);

    @Nullable private LivingEntity held;

    public MetalEffect(EntityType<? extends MetalEffect> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    private static MetalEffect of(Kind kind, Level level, int life, float width) {
        MetalEffect effect = new MetalEffect(TierContent.EFFECT.get(), level);
        effect.entityData.set(KIND, kind.ordinal());
        effect.entityData.set(LIFE, life);
        effect.entityData.set(WIDTH, width);
        return effect;
    }

    /** Holds the target where it is. */
    static void hold(LivingEntity target, int ticks) {
        MetalEffect crystals = of(Kind.CRYSTALS, target.level(), ticks, target.getBbWidth());
        crystals.held = target;
        crystals.setPos(target.position());
        crystals.setYRot(target.getRandom().nextFloat() * 360);
        for (Holder<Attribute> attribute : STILL) {
            AttributeInstance instance = target.getAttribute(attribute);
            if (instance != null) instance.addOrUpdateTransientModifier(new AttributeModifier(HELD, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
        target.hurtMarked = true;
        target.level().addFreshEntity(crystals);
    }

    public Kind kind() {
        return Kind.ALL[Math.clamp(entityData.get(KIND), 0, Kind.ALL.length - 1)];
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float width() {
        return entityData.get(WIDTH);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount >= life() || held != null && !held.isAlive()) discard();
    }

    /** However it ends, whoever it held is let go. */
    @Override
    public void remove(RemovalReason reason) {
        if (held != null) {
            // Two of them may hold the same one: only the last to end lets it go.
            boolean another = !level().getEntitiesOfClass(MetalEffect.class, getBoundingBox().inflate(8), other -> other != this && other.held == held && !other.isRemoved()).isEmpty();
            if (!another) {
                for (Holder<Attribute> attribute : STILL) {
                    AttributeInstance instance = held.getAttribute(attribute);
                    if (instance != null) instance.removeModifier(HELD);
                }
            }
            held = null;
        }
        super.remove(reason);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(LIFE, 20).define(WIDTH, 1F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3 + width());
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }
}
