package io.github.felipebfranco.soberania.bridge.fate;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.SkillUtils;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.TensuraSkillInstance;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;

/** The draw of a unique skill: the same pool the pack uses at reincarnation, minus what this player already has or cannot have. */
final class Fate {
    private Fate() {}

    @Nullable
    static ManasSkill skill(String id) {
        ResourceLocation name = ResourceLocation.tryParse(id);
        return name == null ? null : SkillAPI.getSkillRegistry().get(name);
    }

    static MutableComponent name(String id) {
        ManasSkill skill = skill(id);
        MutableComponent name = skill == null ? null : skill.getName();
        return name == null ? Component.literal(id) : name.copy();
    }

    /** What the tome may still give this player. */
    static List<String> candidates(ServerPlayer player, Collection<String> turnedDown) {
        List<String> pool = ReincarnationMenu.getSkillPool().stream().map(ManasSkill::getRegistryName).filter(Objects::nonNull).map(ResourceLocation::toString).toList();
        List<String> barred = new java.util.ArrayList<>(BridgeConfig.FATE_BARRED.get());
        barred.addAll(turnedDown);
        boolean oneOwner = player.level().getGameRules().getBoolean(TensuraGameRules.TRULY_UNIQUE);
        var owners = TensuraStorages.getUniqueStorageFrom(player.server.overworld());
        Predicate<String> off = switchedOff();
        return FateDraw.candidates(pool, List.copyOf(BridgeConfig.FATE_EXTRAS.get()), barred, id -> {
            ManasSkill skill = skill(id);
            return skill == null || SkillUtils.hasSkill(player, skill) || off.test(id) || oneOwner && owners.hasSkill(skill.getRegistryName());
        });
    }

    /** @param reason null when the skill was given; otherwise why it was not, for the player to read. {@code passing} is true when the same skill may work later. */
    record Outcome(@Nullable Component reason, boolean passing) {
        static final Outcome GIVEN = new Outcome(null, false);

        boolean given() {
            return reason == null;
        }
    }

    /** One attempt only. Mysticism hands out free magicules every time it turns a skill down, so those are taken back: a book that is never spent must not be a farm. */
    static Outcome grant(ServerPlayer player, String id) {
        ManasSkill skill = skill(id);
        if (skill == null) return new Outcome(Component.translatable("item.soberania.grimorio_do_destino.motivo.outro"), false);
        TensuraSkillInstance instance = new TensuraSkillInstance(skill);
        CompoundTag tag = instance.getOrCreateTag();
        for (String mark : List.of("NoMagiculeCost", "GiftedInstance")) tag.putBoolean(mark, true);
        if (!BridgeConfig.FATE_CHARGES.get()) tag.putBoolean("NoSoulEnergyCost", true);
        AttributeInstance max = player.getAttribute(TensuraAttributes.MAX_MAGICULE);
        IExistence existence = TensuraStorages.getExistenceFrom(player);
        double maxBefore = max == null ? 0 : max.getBaseValue(), before = existence.getMagicule();
        if (!SkillHelper.learnSkill(player, instance)) {
            if (max != null) max.setBaseValue(maxBefore);
            existence.setMagicule(before);
            existence.markDirty();
            Component energy = missingSoulEnergy(player, skill, instance);
            SoberaniaBridge.LOG.warn("Tome of fate: {} was turned down for {} ({})", id, player.getGameProfile().getName(), energy == null ? "unknown reason" : "soul energy");
            return energy == null ? new Outcome(Component.translatable("item.soberania.grimorio_do_destino.motivo.outro"), false) : new Outcome(energy, true);
        }
        TensuraStorages.getUniqueStorageFrom(player.server.overworld()).addSkill(skill.getRegistryName(), player.getUUID());
        Skills skills = SkillAPI.getSkillsFrom(player);
        skills.getSkill(skill).filter(learned -> learned.canBeToggled(player) && !learned.isToggled()).ifPresent(learned -> {
            learned.setToggled(true);
            learned.markDirty();
            skills.markDirty();
        });
        return Outcome.GIVEN;
    }

    /** Of the candidates, those this player can pay for right now. All of them when none can be paid, so that the refusal says what is missing. */
    static List<String> payable(ServerPlayer player, List<String> candidates) {
        if (!BridgeConfig.FATE_CHARGES.get()) return candidates;
        List<String> paid = candidates.stream().filter(id -> {
            ManasSkill skill = skill(id);
            return skill != null && missingSoulEnergy(player, skill, new TensuraSkillInstance(skill)) == null;
        }).toList();
        return paid.isEmpty() ? candidates : paid;
    }

    /** Mysticism asks soul energy for a unique skill. It has no API jar here, so it is read by name; null when that was not the reason or cannot be known. */
    @Nullable
    private static Component missingSoulEnergy(ServerPlayer player, ManasSkill skill, TensuraSkillInstance instance) {
        if (!BridgeConfig.FATE_CHARGES.get() || !ModList.get().isLoaded("mysticism") || !(skill instanceof TensuraSkill unique)) return null;
        try {
            Object soul = Class.forName("io.github.Memoires.mysticism.storage.MysticismStorages").getMethod("getSoulEnergyFrom", LivingEntity.class).invoke(null, player);
            double has = (double) Class.forName("io.github.Memoires.mysticism.storage.soulEnergy.ISoulEnergy").getMethod("getSoulEnergy").invoke(soul);
            Class<?> type = Class.forName("io.github.Memoires.mysticism.config.MysticismGeneralConfig");
            Object general = type.getField("General").get(Class.forName("io.github.manasmods.manascore.config.ConfigRegistry").getMethod("getConfig", Class.class).invoke(null, type));
            double needs = unique.getAcquiringMagiculeCost(instance) * general.getClass().getField("seCostMultiplier").getInt(general);
            return has >= needs ? null : Component.translatable("item.soberania.grimorio_do_destino.motivo.energia", whole(Math.ceil(needs)), whole(Math.floor(has)));
        } catch (ReflectiveOperationException e) {
            SoberaniaBridge.LOG.warn("Tome of fate: could not read the soul energy", e);
            return null;
        }
    }

    private static String whole(double number) {
        return String.format(Locale.ROOT, "%.0f", number);
    }

    /** The mod that switches skills off has no API to compile against. Without it, or if it changes, it still turns the skill down on its own. */
    private static Predicate<String> switchedOff() {
        if (!ModList.get().isLoaded("tensura_skill_disabled")) return id -> false;
        try {
            Class<?> type = Class.forName("com.tensuraskilldisabled.config.SkillBlacklistConfig");
            Object config = type.getMethod("getInstance").invoke(null);
            Method isDisabled = type.getMethod("isDisabled", String.class);
            return id -> {
                try {
                    return (boolean) isDisabled.invoke(config, id);
                } catch (ReflectiveOperationException e) {
                    return false;
                }
            };
        } catch (ReflectiveOperationException e) {
            SoberaniaBridge.LOG.warn("Tome of fate: could not read which skills are switched off", e);
            return id -> false;
        }
    }
}
