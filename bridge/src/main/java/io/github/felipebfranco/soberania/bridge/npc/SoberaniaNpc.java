package io.github.felipebfranco.soberania.bridge.npc;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.util.Mth;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** A person of the capital, or an envoy from another nation: stands still, cannot be hurt, talks and sells. What it says comes from its {@link NpcDefinition}. */
public final class SoberaniaNpc extends PathfinderMob implements Merchant {
    private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(SoberaniaNpc.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> ENTHRONED = SynchedEntityData.defineId(SoberaniaNpc.class, EntityDataSerializers.BOOLEAN);
    /** What it is saying aloud right now, or nothing. */
    private static final EntityDataAccessor<String> SAYING = SynchedEntityData.defineId(SoberaniaNpc.class, EntityDataSerializers.STRING);
    /** Seated, with the wheel above the head. As wide as fits between the arms of the throne, so that whoever stands before it can reach. */
    private static final EntityDimensions SEATED = EntityDimensions.scalable(1.9F, 3.8F).withEyeHeight(2.7F);
    /** The core of the emperor's weapon, from his feet when he faces south; the model says where it is. */
    public static final Vec3 WEAPON_HEAD = new Vec3(3.6, 4.3, 0.7);
    private static final DustParticleOptions MANA = new DustParticleOptions(new Vector3f(0.72F, 0.36F, 1), 0.5F);
    private static final String TAG_NPC = "SoberaniaNpc";
    private static final String TAG_NATION = "SoberaniaNation";
    private static final String TAG_HOST = "SoberaniaHost";
    private static final String TAG_TITLE = "SoberaniaTitle";
    private static final String TAG_POST = "SoberaniaPost";

    private ResourceLocation npcId = ResourceLocation.fromNamespaceAndPath("soberania", "desconhecido");
    /** For an envoy: the nation it speaks for and the one it was sent to. Zero for everyone else. */
    private int nation;
    private int host;
    private String title = "";
    /** Where a guard on duty looks when nobody is near. */
    private @Nullable Float post;
    private int silentAt;
    private @Nullable Player customer;
    private MerchantOffers offers = new MerchantOffers();

    public SoberaniaNpc(EntityType<? extends SoberaniaNpc> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 100)
            .add(Attributes.MOVEMENT_SPEED, 0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    public ResourceLocation npcId() {
        return npcId;
    }

    /** A texture of this mod, and after an "@", if any, the player whose skin is worn over it. */
    public String skin() {
        return entityData.get(SKIN);
    }

    public boolean isEnthroned() {
        return entityData.get(ENTHRONED);
    }

    boolean hasSayings() {
        NpcDefinition definition = definition();
        return definition != null && !definition.sayings().isEmpty();
    }

    void say(String text, int ticks) {
        entityData.set(SAYING, text);
        silentAt = tickCount + ticks;
    }

    public String saying() {
        return entityData.get(SAYING);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!saying().isEmpty() && tickCount >= silentAt) entityData.set(SAYING, "");
    }

    public @Nullable NpcDefinition definition() {
        return NpcDefinitions.get(npcId);
    }

    public void become(ResourceLocation id) {
        npcId = id;
        refresh();
    }

    public void represent(ResourceLocation id, int nation, int host, String title) {
        this.nation = nation;
        this.host = host;
        this.title = title;
        become(id);
    }

    public void standGuard(float yaw) {
        post = yaw;
    }

    public boolean isEnvoy() {
        return nation != 0;
    }

    public int nation() {
        return nation;
    }

    public int host() {
        return host;
    }

    /** Applies name, skin and held item again, so that edited files reach NPCs that already exist. */
    private void refresh() {
        NpcDefinition definition = definition();
        if (definition == null) return;
        String name = title.isEmpty() ? definition.name() : title;
        setCustomName(NpcTexts.isKey(name) ? Component.translatable(name) : Component.literal(name));
        setCustomNameVisible(true);
        entityData.set(SKIN, definition.skin() + definition.player().map(player -> "@" + player).orElse(""));
        entityData.set(ENTHRONED, definition.pose() == NpcDefinition.Posture.ENTHRONED);
        setItemSlot(EquipmentSlot.MAINHAND, definition.hand().map(ItemStack::copy).orElse(ItemStack.EMPTY));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, "aldeao");
        builder.define(ENTHRONED, false);
        builder.define(SAYING, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ENTHRONED.equals(key)) refreshDimensions();
    }

    // On the throne: the size of the seat, the body always to the front, and nothing that would shift it.

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return isEnthroned() ? SEATED : super.getDefaultDimensions(pose);
    }

    /** The seat and the weapon floating by its side reach farther than what can be clicked. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return isEnthroned() ? seen(super.getBoundingBoxForCulling()) : super.getBoundingBoxForCulling();
    }

    public static AABB seen(AABB seat) {
        return seat.inflate(4.3, 0, 4.3).expandTowards(0, 2.2, 0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && isEnthroned() && random.nextInt(8) == 0) shedMana();
    }

    /** Now and then a mote of mana comes off the head of the floating weapon. */
    private void shedMana() {
        Vec3 at = position().add(WEAPON_HEAD.yRot(-yBodyRot * Mth.DEG_TO_RAD));
        level().addParticle(MANA, at.x + random.nextGaussian() * 0.4, at.y + random.nextGaussian() * 0.6, at.z + random.nextGaussian() * 0.4, 0, 0.02, 0);
    }

    @Override
    public boolean fudgePositionAfterSizeChange(EntityDimensions before) {
        return !isEnthroned() && super.fudgePositionAfterSizeChange(before);
    }

    @Override
    protected float tickHeadTurn(float yaw, float step) {
        if (!isEnthroned()) return super.tickHeadTurn(yaw, step);
        yBodyRot = getYRot();
        return step;
    }

    @Override
    public void travel(Vec3 direction) {
        if (!isEnthroned()) super.travel(direction);
    }

    @Override
    public boolean isPushedByFluid() {
        return !isEnthroned() && super.isPushedByFluid();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(2, new KeepWatchGoal());
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(TAG_NPC, npcId.toString());
        if (post != null) tag.putFloat(TAG_POST, post);
        if (isEnvoy()) {
            tag.putInt(TAG_NATION, nation);
            tag.putInt(TAG_HOST, host);
            tag.putString(TAG_TITLE, title);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(TAG_NPC));
        if (id != null) npcId = id;
        nation = tag.getInt(TAG_NATION);
        host = tag.getInt(TAG_HOST);
        title = tag.getString(TAG_TITLE);
        post = tag.contains(TAG_POST) ? tag.getFloat(TAG_POST) : null;
        refresh();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) NpcDialogue.open(serverPlayer, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A guard with nobody to look at faces the way of the post again. */
    private final class KeepWatchGoal extends Goal {
        KeepWatchGoal() {
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return post != null;
        }

        @Override
        public void tick() {
            if (post == null) return;
            float angle = post * Mth.DEG_TO_RAD;
            getLookControl().setLookAt(getX() - Mth.sin(angle) * 8, getEyeY(), getZ() + Mth.cos(angle) * 8);
        }
    }

    // Nothing moves or hurts it; /kill and falling out of the world still work.

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    // Shop. The vanilla menu wants a merchant that is an entity with a single customer, so every player gets a counter
    // of their own: a copy of this NPC that is never placed in the world. Nobody waits in line.

    @SuppressWarnings("unchecked")
    public boolean openShop(ServerPlayer player) {
        NpcDefinition definition = definition();
        if (definition == null || definition.trades().isEmpty()) return false;
        SoberaniaNpc counter = new SoberaniaNpc((EntityType<? extends SoberaniaNpc>) getType(), level());
        counter.setPos(position());
        counter.customer = player;
        counter.offers = definition.offers();
        counter.openTradingScreen(player, getDisplayName(), 0);
        return true;
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        customer = player;
    }

    @Override
    public @Nullable Player getTradingPlayer() {
        return customer;
    }

    @Override
    public MerchantOffers getOffers() {
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {}

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {}

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }
}
