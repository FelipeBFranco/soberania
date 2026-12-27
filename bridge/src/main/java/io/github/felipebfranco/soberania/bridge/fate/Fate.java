package io.github.felipebfranco.soberania.bridge.fate;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.SkillUtils;
import io.github.manasmods.tensura.ability.TensuraSkillInstance;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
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

    /** One attempt only: Mysticism hands out free magicules every time it turns a skill down, so trying again in a loop would be a farm. */
    static boolean grant(ServerPlayer player, String id) {
        ManasSkill skill = skill(id);
        if (skill == null) return false;
        TensuraSkillInstance instance = new TensuraSkillInstance(skill);
        CompoundTag tag = instance.getOrCreateTag();
        for (String mark : List.of("NoSoulEnergyCost", "NoMagiculeCost", "GiftedInstance")) tag.putBoolean(mark, true);
        if (!SkillHelper.learnSkill(player, instance)) {
            SoberaniaBridge.LOG.warn("Tome of fate: {} was turned down for {}", id, player.getGameProfile().getName());
            return false;
        }
        TensuraStorages.getUniqueStorageFrom(player.server.overworld()).addSkill(skill.getRegistryName(), player.getUUID());
        Skills skills = SkillAPI.getSkillsFrom(player);
        skills.getSkill(skill).filter(learned -> learned.canBeToggled(player) && !learned.isToggled()).ifPresent(learned -> {
            learned.setToggled(true);
            learned.markDirty();
            skills.markDirty();
        });
        return true;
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
