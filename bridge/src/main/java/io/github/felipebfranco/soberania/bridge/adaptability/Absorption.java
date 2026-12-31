package io.github.felipebfranco.soberania.bridge.adaptability;

import dev.architectury.event.EventResult;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.compat.AdaptabilityWatch;
import io.github.felipebfranco.soberania.bridge.mission.Feats;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.EntityEvents;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.skill.unique.StarvedSkill;
import io.github.manasmods.tensura.data.TensuraEntityTags;
import io.github.manasmods.tensura.entity.human.CloneEntity;
import io.github.manasmods.tensura.event.TensuraSkillEvents;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What the bearer of Adaptability kills becomes part of it, for good. It follows Tensura's own Gluttony: each kind of creature gives its
 * attributes once, and unique and ultimate skills are never taken. Gluttony writes on the player's own numbers, which death and rebirth
 * change; here the total is kept apart, where the game keeps what outlives the player's body, and is added on top of whatever the
 * player is at the moment. A body only holds so much of it: the rest is kept, and counts once the player's own energy has grown.
 */
public final class Absorption {
    private static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "absorvido");
    private static final String ROOT = "soberania_absorvido";
    private static final String KINDS = "especies";
    private static final String TOTALS = "atributos";
    private static final String ABILITIES = "habilidades";
    /** The player chose to start over, and the abilities come back once the new life has begun. */
    private static final String REBORN = "renascendo";

    /** For these the creature's number says it all. For the others it is what the creature has beyond the usual for anyone. */
    private static final Set<Holder<Attribute>> WHOLE = Set.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR,
        Attributes.ARMOR_TOUGHNESS, TensuraAttributes.MAX_SPIRITUAL_HEALTH);
    private static final int CHECK_TICKS = 40, SHOWN = 6;
    private static final Locale PT_BR = Locale.of("pt", "BR");

    /** The rooms of the config, read again only when it changes. */
    private static List<? extends String> roomLines = List.of();
    private static List<AbsorbRules.Room> rooms = List.of();

    private Absorption() {}

    /** Only called when the mod of the skill is there. */
    public static void register() {
        // Where Tensura gives its own energy for a kill: nothing can still save the victim.
        EntityEvents.DEATH_EVENT_LAST.register((victim, source) -> {
            if (!victim.level().isClientSide() && !victim.isAlive()) onDeath(victim, source);
            return EventResult.pass();
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            apply(player);
            Feats.absorbed(player, read(player).getCompound(KINDS));
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Absorption::onClone);
        NeoForge.EVENT_BUS.addListener(Absorption::onServerTick);
    }

    private static void onDeath(LivingEntity victim, DamageSource source) {
        ServerPlayer bearer = killer(victim, source);
        if (bearer != null && bearer != victim && BridgeConfig.ABSORB.get() && AdaptabilityWatch.isOn(bearer)) take(bearer, victim);
    }

    /** As Tensura counts it: arrows for the archer, clones and summoned creatures for whoever made them. Tamed ones kill for themselves. */
    @Nullable
    private static ServerPlayer killer(LivingEntity victim, DamageSource source) {
        Entity killer = source.getEntity() != null ? source.getEntity() : victim.getKillCredit();
        if (killer instanceof CloneEntity clone) killer = clone.getOwner();
        if (killer instanceof LivingEntity living && !(killer instanceof Player) && living.level() instanceof ServerLevel level) {
            IExistence existence = TensuraStorages.getExistenceFrom(living);
            UUID summoner = existence == null ? null : existence.getSummoner();
            if (summoner != null) killer = level.getEntity(summoner);
        }
        return killer instanceof ServerPlayer player && !(player instanceof FakePlayer) ? player : null;
    }

    /** What one creature gives when nothing of its kind was taken yet, for each attribute, times {@code part}. Empty if it has no energy to take. */
    static Map<Holder<Attribute>, Double> worth(LivingEntity victim, double part) {
        Map<Holder<Attribute>, Double> gains = new LinkedHashMap<>();
        double aura = victim.getAttributes().hasAttribute(TensuraAttributes.MAX_AURA) ? victim.getAttributeBaseValue(TensuraAttributes.MAX_AURA) : 0;
        double magicules = victim.getAttributes().hasAttribute(TensuraAttributes.MAX_MAGICULE) ? victim.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE) : 0;
        double scale = AbsorbRules.energyScale(aura, magicules, EnergyHelper.CONFIG.maximumEPSteal);
        BuiltInRegistries.ATTRIBUTE.holders().forEach(attribute -> {
            if (!victim.getAttributes().hasAttribute(attribute) || isLeftOut(attribute)) return;
            double base = victim.getAttributeBaseValue(attribute);
            double whole;
            if (attribute.is(TensuraAttributes.MAX_AURA.unwrapKey().orElseThrow()) || attribute.is(TensuraAttributes.MAX_MAGICULE.unwrapKey().orElseThrow())) whole = base * scale;
            else whole = WHOLE.stream().anyMatch(one -> one.value() == attribute.value()) ? base : base - attribute.value().getDefaultValue();
            if (Double.isFinite(whole) && whole * part > 1e-6) gains.put(attribute, whole * part);
        });
        return gains;
    }

    /** How much this creature counts, from 0 to 1, by the rules Tensura uses for its energy. */
    static double worthOf(LivingEntity victim) {
        if (victim.getType().is(TensuraEntityTags.EP_DROP_EXCLUDED) || victim.getType().is(TensuraEntityTags.NO_EP_PLUNDER)) return 0;
        // Someone's pet is not prey, or it could be bred for this.
        if (victim instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return 0;
        if (victim instanceof Player && !TensuraGameRules.canEpSteal(victim.level())) return 0;
        IExistence existence = TensuraStorages.getExistenceFrom(victim);
        if (existence == null || existence.isSkippingEPDrop()) return 0;
        double whole = EnergyHelper.getBaseMaxEP(victim);
        return whole <= 0 ? 0 : EnergyHelper.getEPGain(victim) / whole;
    }

    static void take(ServerPlayer bearer, LivingEntity victim) {
        double worth = worthOf(victim);
        if (worth <= 0) return;
        boolean mastered = AdaptabilityWatch.isMastered(bearer);
        String kind = EntityType.getKey(victim.getType()).toString();
        CompoundTag root = read(bearer);
        CompoundTag kinds = root.getCompound(KINDS);
        double whole = Foes.part(victim, mastered);
        double part = AbsorbRules.fresh(whole, worth, kinds.getDouble(kind), BridgeConfig.ABSORB_ONCE.get());

        Map<Holder<Attribute>, Double> gains = Map.of();
        boolean allFits = true;
        if (part > 1e-6) {
            gains = worth(victim, part);
            CompoundTag totals = root.getCompound(TOTALS);
            gains.keySet().removeIf(attribute -> bearer.getAttribute(attribute) == null);
            gains.forEach((attribute, amount) -> totals.putDouble(id(attribute), totals.getDouble(id(attribute)) + amount));
            kinds.putDouble(kind, Math.max(kinds.getDouble(kind), whole * Math.min(1, worth)));
            root.put(KINDS, kinds);
            root.put(TOTALS, totals);
            write(bearer, root);
            Map<Holder<Attribute>, Double> felt = new LinkedHashMap<>();
            gains.keySet().forEach(attribute -> felt.put(attribute, -absorbed(bearer, attribute)));
            apply(bearer);
            felt.replaceAll((attribute, before) -> Math.max(0, before + absorbed(bearer, attribute)));
            for (Map.Entry<Holder<Attribute>, Double> gain : gains.entrySet()) if (felt.get(gain.getKey()) < gain.getValue() - 1e-6) allFits = false;
            fill(bearer, felt);
            Feats.absorbed(bearer, kinds);
        }
        List<ManasSkill> learned = takeAbilities(bearer, victim, mastered);
        if (!gains.isEmpty() || !learned.isEmpty()) tell(bearer, victim, gains, learned, allFits);
    }

    /** What was gained comes full, as Gluttony does with the energy. */
    private static void fill(ServerPlayer bearer, Map<Holder<Attribute>, Double> gains) {
        if (!bearer.isAlive()) return;
        gains.forEach((attribute, amount) -> {
            if (attribute.value() == Attributes.MAX_HEALTH.value()) bearer.heal(amount.floatValue());
            else if (attribute.value() == TensuraAttributes.MAX_AURA.value()) EnergyHelper.gainAura(bearer, amount, EnergyHelper.GainType.NORMAL);
            else if (attribute.value() == TensuraAttributes.MAX_MAGICULE.value()) EnergyHelper.gainMagicule(bearer, amount, EnergyHelper.GainType.NORMAL);
        });
    }

    // Abilities.

    private static List<ManasSkill> takeAbilities(ServerPlayer bearer, LivingEntity victim, boolean mastered) {
        if (victim.getType().is(TensuraEntityTags.NO_SKILL_PLUNDER)) return List.of();
        Skills own = SkillAPI.getSkillsFrom(bearer);
        List<ManasSkill> list = abilitiesOf(victim);
        if (list.isEmpty()) return List.of();
        List<ManasSkill> missing = list.stream().filter(skill -> own.getSkill(skill).filter(known -> known.getMastery() >= 0 && !known.isTemporarySkill()).isEmpty()).toList();

        List<ManasSkill> learned = new ArrayList<>();
        for (ManasSkill skill : AbsorbRules.pick(list.size(), missing, mastered, bearer.getRandom()::nextInt)) {
            Changeable<ManasSkill> taken = Changeable.of(skill);
            if (TensuraSkillEvents.SKILL_PLUNDER.invoker().plunder(victim, bearer, false, taken).isFalse() || taken.get() == null) continue;
            if (teach(bearer, taken.get())) learned.add(taken.get());
        }
        if (learned.isEmpty()) return learned;
        CompoundTag root = read(bearer);
        ListTag kept = root.getList(ABILITIES, Tag.TAG_STRING);
        for (ManasSkill skill : learned) {
            StringTag name = StringTag.valueOf(String.valueOf(skill.getRegistryName()));
            if (!kept.contains(name)) kept.add(name);
        }
        root.put(ABILITIES, kept);
        write(bearer, root);
        return learned;
    }

    /** The same choice Gluttony makes: no unique, no ultimate, no magic, nothing Tensura marks as impossible to take. */
    static List<ManasSkill> abilitiesOf(LivingEntity victim) {
        return SkillAPI.getSkillsFrom(victim).getLearnedSkills().stream()
            .filter(skill -> !skill.isTemporarySkill() && skill.getMastery() >= 0 && StarvedSkill.canGain(skill)).map(ManasSkillInstance::getSkill).toList();
    }

    /** Free: it was paid with a life. */
    private static boolean teach(ServerPlayer bearer, ManasSkill skill) {
        ManasSkillInstance instance = skill.createDefaultInstance();
        CompoundTag tag = instance.getOrCreateTag();
        tag.putBoolean("NoMagiculeCost", true);
        tag.putBoolean("NoSoulEnergyCost", true);
        instance.setMastery(Math.max(0, instance.getMastery()));
        return SkillHelper.learnSkill(bearer, instance, -1, null);
    }

    // The player's body changes; this stays.

    private static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag old = read(event.getOriginal());
        if (!old.isEmpty()) write(player, old);
        apply(player);
        if (event.isWasDeath()) player.setHealth(player.getMaxHealth());
        else player.setHealth(event.getOriginal().getHealth());
    }

    /** Rebirth takes the abilities away, and the race sets every number again. */
    public static void onStartedOver(ServerPlayer player) {
        CompoundTag root = read(player);
        if (root.isEmpty()) return;
        root.putBoolean(REBORN, true);
        write(player, root);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        int now = event.getServer().getTickCount();
        if (now % CHECK_TICKS != 0) return;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            CompoundTag root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT);
            if (root.isEmpty()) continue;
            // Some mods wipe the modifiers of an attribute. Costs nothing when all is as it should be.
            apply(player);
            if (root.getBoolean(REBORN) && TensuraStorages.getPlayerDataFrom(player).getInResetProgress() == 0) comeBack(player);
        }
    }

    private static void comeBack(ServerPlayer player) {
        CompoundTag root = read(player);
        root.remove(REBORN);
        write(player, root);
        Skills own = SkillAPI.getSkillsFrom(player);
        int back = 0;
        for (Tag name : root.getList(ABILITIES, Tag.TAG_STRING)) {
            ManasSkill skill = SkillAPI.getSkillRegistry().get(ResourceLocation.tryParse(name.getAsString()));
            if (skill != null && own.getSkill(skill).isEmpty() && teach(player, skill)) back++;
        }
        player.sendSystemMessage(Component.literal("✦ Você renasceu, e o que a Adaptabilidade absorveu veio junto"
            + (back == 0 ? "." : back == 1 ? ", com 1 habilidade." : ", com " + back + " habilidades.")).withStyle(ChatFormatting.GOLD));
    }

    /** Puts the totals on top of the player's own numbers, or takes them off if the config says so. */
    static void apply(ServerPlayer player) {
        CompoundTag totals = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getCompound(TOTALS);
        for (String name : totals.getAllKeys()) {
            Holder<Attribute> attribute = attribute(name);
            AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
            if (instance == null) continue;
            double amount = BridgeConfig.ABSORB.get() && !isLeftOut(attribute)
                ? Math.min(Math.min(totals.getDouble(name), AbsorbRules.limit(BridgeConfig.ABSORB_LIMITS.get(), name)), holds(player, attribute)) : 0;
            AttributeModifier now = instance.getModifier(MODIFIER);
            boolean less = now != null && amount < now.amount();
            if (amount <= 0) {
                if (now != null) instance.removeModifier(MODIFIER);
            } else if (now == null || now.amount() != amount) {
                // Saved with the player, or the life above the usual would be cut when the player loads.
                instance.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_VALUE));
            }
            if (less) spill(player);
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** How much of one absorbed attribute this body can take. */
    private static double holds(ServerPlayer player, Holder<Attribute> attribute) {
        Attribute one = attribute.value();
        double more = AdaptabilityWatch.isMastered(player) ? AbsorbRules.ROOM_MASTERED : 1;
        if (one == TensuraAttributes.MAX_AURA.value() || one == TensuraAttributes.MAX_MAGICULE.value()) {
            double times = BridgeConfig.ABSORB_ENERGY_ROOM.get();
            return times <= 0 ? Double.POSITIVE_INFINITY : player.getAttributeBaseValue(attribute) * times * more;
        }
        AbsorbRules.Room room = AbsorbRules.room(rooms(), ownEnergy(player));
        if (room == null) return Double.POSITIVE_INFINITY;
        double most = one == Attributes.MAX_HEALTH.value() ? room.life() : one == Attributes.ATTACK_DAMAGE.value() ? room.attack()
            : one == Attributes.ARMOR.value() ? room.armor() : one == Attributes.ARMOR_TOUGHNESS.value() ? room.toughness()
            : one == TensuraAttributes.MAX_SPIRITUAL_HEALTH.value() ? room.spirit() : Double.POSITIVE_INFINITY;
        return most * more;
    }

    /** Without what was absorbed, or absorbing would make room for itself. */
    private static double ownEnergy(ServerPlayer player) {
        return player.getAttributeBaseValue(TensuraAttributes.MAX_AURA) + player.getAttributeBaseValue(TensuraAttributes.MAX_MAGICULE);
    }

    private static List<AbsorbRules.Room> rooms() {
        List<? extends String> lines = BridgeConfig.ABSORB_ROOMS.get();
        if (!lines.equals(roomLines)) {
            rooms = AbsorbRules.rooms(lines);
            roomLines = List.copyOf(lines);
        }
        return rooms;
    }

    /** What no longer fits goes away with the room it had: Tensura poisons whoever holds more energy than it can. */
    private static void spill(ServerPlayer player) {
        IExistence existence = TensuraStorages.getExistenceFrom(player);
        if (existence == null) return;
        if (existence.getMagicule() > EnergyHelper.getMaxMagicule(player)) existence.setMagicule(EnergyHelper.getMaxMagicule(player));
        if (existence.getAura() > EnergyHelper.getMaxAura(player)) existence.setAura(EnergyHelper.getMaxAura(player));
        existence.markDirty();
    }

    /** The absorbed energy also counts where Tensura asks how strong the player is, as it does for what Gluttony takes. */
    public static double absorbedEnergy(LivingEntity entity) {
        return entity instanceof Player ? absorbed(entity, TensuraAttributes.MAX_AURA) + absorbed(entity, TensuraAttributes.MAX_MAGICULE) : 0;
    }

    static double absorbed(LivingEntity entity, Holder<Attribute> attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);
        AttributeModifier modifier = instance == null ? null : instance.getModifier(MODIFIER);
        return modifier == null ? 0 : modifier.amount();
    }

    static CompoundTag read(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).copy();
    }

    /** The game itself carries this part of the data to the player's next body. */
    static void write(Player player, CompoundTag root) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(ROOT, root);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** Takes everything back, except abilities already learned. For whoever runs the server. */
    static void forget(ServerPlayer player) {
        for (String name : read(player).getCompound(TOTALS).getAllKeys()) {
            Holder<Attribute> attribute = attribute(name);
            AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
            if (instance != null) instance.removeModifier(MODIFIER);
        }
        spill(player);
        player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).remove(ROOT);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    static boolean isLeftOut(Holder<Attribute> attribute) {
        return BridgeConfig.ABSORB_NOT.get().contains(id(attribute)) || BridgeConfig.ABSORB_BROKEN.get().contains(id(attribute));
    }

    static String id(Holder<Attribute> attribute) {
        return String.valueOf(BuiltInRegistries.ATTRIBUTE.getKey(attribute.value()));
    }

    @Nullable
    private static Holder<Attribute> attribute(String name) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        return id == null ? null : BuiltInRegistries.ATTRIBUTE.getHolder(id).orElse(null);
    }

    // Words.

    private static void tell(ServerPlayer bearer, LivingEntity victim, Map<Holder<Attribute>, Double> gains, List<ManasSkill> learned, boolean allFits) {
        MutableComponent news = Component.literal("✦ Absorvido de ").append(victim.getType().getDescription()).append(": ").withStyle(ChatFormatting.GOLD);
        news.append(list(gains).withStyle(ChatFormatting.YELLOW));
        if (!learned.isEmpty()) {
            if (!gains.isEmpty()) news.append(Component.literal("; "));
            news.append(Component.literal(learned.size() == 1 ? "habilidade " : "habilidades ").append(names(learned)).withStyle(ChatFormatting.AQUA));
        }
        if (!allFits) news.append(Component.literal(" (parte fica guardada até você evoluir)").withStyle(ChatFormatting.GRAY));
        bearer.sendSystemMessage(news);
    }

    private static MutableComponent names(Collection<ManasSkill> skills) {
        MutableComponent names = Component.empty();
        int i = 0;
        for (ManasSkill skill : skills) {
            if (i++ > 0) names.append(", ");
            names.append(skill.getName() == null ? Component.literal(String.valueOf(skill.getRegistryName())) : skill.getName());
        }
        return names;
    }

    /** The biggest names first, then how many more there are. */
    private static MutableComponent list(Map<Holder<Attribute>, Double> amounts) {
        List<Holder<Attribute>> order = new ArrayList<>(amounts.keySet());
        order.sort((a, b) -> Integer.compare(rank(a), rank(b)));
        MutableComponent text = Component.empty();
        for (int i = 0; i < Math.min(SHOWN, order.size()); i++) {
            if (i > 0) text.append(", ");
            text.append("+" + number(amounts.get(order.get(i))) + " ").append(Component.translatable(order.get(i).value().getDescriptionId()));
        }
        if (order.size() > SHOWN) text.append(" e mais " + (order.size() - SHOWN));
        return text;
    }

    private static int rank(Holder<Attribute> attribute) {
        List<Attribute> first = List.of(Attributes.MAX_HEALTH.value(), TensuraAttributes.MAX_MAGICULE.value(), TensuraAttributes.MAX_AURA.value(),
            Attributes.ATTACK_DAMAGE.value(), Attributes.ARMOR.value(), TensuraAttributes.MAX_SPIRITUAL_HEALTH.value());
        int index = first.indexOf(attribute.value());
        return index < 0 ? first.size() : index;
    }

    static String number(double amount) {
        return amount >= 100 ? String.format(PT_BR, "%,.0f", amount) : String.format(PT_BR, amount == Math.rint(amount) ? "%.0f" : "%.2f", amount);
    }

    /** Everything absorbed so far, for the player to read. */
    static List<Component> describe(ServerPlayer player) {
        CompoundTag root = read(player);
        List<Component> lines = new ArrayList<>();
        if (root.isEmpty()) return List.of(Component.literal("Nada absorvido ainda: mate criaturas que tenham magícula, com a habilidade ligada."));
        lines.add(Component.literal("Absorvido de " + (root.getCompound(KINDS).size() == 1 ? "1 espécie:" : root.getCompound(KINDS).size() + " espécies:")).withStyle(ChatFormatting.GOLD));
        CompoundTag totals = root.getCompound(TOTALS);
        List<Holder<Attribute>> order = new ArrayList<>();
        for (String name : totals.getAllKeys()) if (attribute(name) != null) order.add(attribute(name));
        order.sort((a, b) -> Integer.compare(rank(a), rank(b)));
        boolean waits = false;
        for (Holder<Attribute> attribute : order) {
            double kept = totals.getDouble(id(attribute)), counts = absorbed(player, attribute);
            if (isLeftOut(attribute)) continue;
            MutableComponent line = Component.literal("  +" + number(counts) + " ").append(Component.translatable(attribute.value().getDescriptionId()));
            if (counts < kept - 0.005) {
                waits = true;
                line.append(Component.literal(" (guardado: " + number(kept) + ")").withStyle(ChatFormatting.GRAY));
            }
            lines.add(line);
        }
        AbsorbRules.Room next = AbsorbRules.next(rooms(), ownEnergy(player));
        if (waits && next != null) {
            double more = AdaptabilityWatch.isMastered(player) ? AbsorbRules.ROOM_MASTERED : 1;
            lines.add(Component.literal("  O seu corpo aguenta mais quando o seu próprio EP chegar a " + number(next.energy()) + ": até +" + number(next.life() * more)
                + " de vida e +" + number(next.attack() * more) + " de ataque.").withStyle(ChatFormatting.GRAY));
        }
        ListTag abilities = root.getList(ABILITIES, Tag.TAG_STRING);
        List<ManasSkill> skills = new ArrayList<>();
        for (Tag name : abilities) {
            ManasSkill skill = SkillAPI.getSkillRegistry().get(ResourceLocation.tryParse(name.getAsString()));
            if (skill != null) skills.add(skill);
        }
        if (!skills.isEmpty()) lines.add(Component.literal("  Habilidades (" + skills.size() + "): ").append(names(skills)).withStyle(ChatFormatting.AQUA));
        return lines;
    }
}
