package io.github.felipebfranco.soberania.bridge.compat;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.race.TensuraRace;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Magicules, aura and soul energy are always a number. One sum gone wrong would be saved with the player, and nothing would ever bring it
 * back: whatever is added to or taken from "not a number" is still not a number.
 */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID)
public final class SoundEnergy {
    private static final Logger LOGGER = LoggerFactory.getLogger(SoundEnergy.class);
    private static final int WARNINGS = 20;

    private static int refused;

    private SoundEnergy() {}

    /** What to write in place of a sum that is not a number. Reaching here is a mistake somewhere else, so it says where. */
    public static double orElse(double wanted, double before, String what) {
        if (Double.isFinite(wanted)) return wanted;
        if (refused++ < WARNINGS) LOGGER.error("Refused to write {} as {}", wanted, what, new IllegalStateException("Who asked"));
        return Double.isFinite(before) ? before : 0;
    }

    /** How many times it had to refuse, for the proof. */
    static int refused() {
        return refused;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        List<String> repaired = repair(event.getEntity());
        if (!repaired.isEmpty()) LOGGER.warn("{} came in with broken numbers, now repaired: {}", event.getEntity().getGameProfile().getName(), repaired);
    }

    /** Brings back what was already saved broken. The maximum that was lost is not written anywhere, so it goes back to what the race begins with. */
    static List<String> repair(LivingEntity entity) {
        List<String> repaired = new ArrayList<>();
        for (Holder.Reference<Attribute> attribute : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
            if (!entity.getAttributes().hasAttribute(attribute)) continue;
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance == null) continue;
            boolean energy = attribute.is(TensuraAttributes.MAX_MAGICULE) || attribute.is(TensuraAttributes.MAX_AURA);
            for (AttributeModifier modifier : List.copyOf(instance.getModifiers())) {
                if (isBroken(modifier.amount(), energy)) {
                    instance.removeModifier(modifier);
                    repaired.add(attribute.getRegisteredName() + " (" + modifier.id() + ")");
                }
            }
            if (isBroken(instance.getBaseValue(), energy)) {
                instance.setBaseValue(energy ? first(entity, attribute) : attribute.value().getDefaultValue());
                repaired.add(attribute.getRegisteredName());
            }
        }
        IExistence existence = TensuraStorages.getExistenceFrom(entity);
        if (existence == null) return repaired;
        int before = repaired.size();
        if (!Double.isFinite(existence.getMagicule())) {
            existence.setMagicule(EnergyHelper.getMaxMagicule(entity));
            repaired.add("magicule");
        }
        if (!Double.isFinite(existence.getAura())) {
            existence.setAura(EnergyHelper.getMaxAura(entity));
            repaired.add("aura");
        }
        if (!Double.isFinite(existence.getGainedEP())) {
            existence.setGainedEP(0);
            repaired.add("gained EP");
        }
        if (repaired.size() > before) existence.markDirty();
        return repaired;
    }

    /** Other mods may mean it when they make some other attribute endless. */
    private static boolean isBroken(double value, boolean energy) {
        return Double.isNaN(value) || energy && Double.isInfinite(value);
    }

    private static double first(LivingEntity entity, Holder<Attribute> attribute) {
        double least = attribute.value().getDefaultValue();
        return RaceAPI.getRaceFrom(entity).getRace().map(race -> race.getRace() instanceof TensuraRace kind
            ? Math.max(least, attribute.is(TensuraAttributes.MAX_AURA) ? kind.getMaxBaseAura() : kind.getMaxBaseMagicule()) : least).orElse(least);
    }
}
