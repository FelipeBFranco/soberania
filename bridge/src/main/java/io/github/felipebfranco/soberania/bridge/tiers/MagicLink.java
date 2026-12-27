package io.github.felipebfranco.soberania.bridge.tiers;

import com.hollingsworth.arsnouveau.api.event.SpellCastEvent;
import com.hollingsworth.arsnouveau.api.event.SpellCostCalcEvent;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import io.github.manasmods.tensura.ability.magic.Magic;
import io.github.manasmods.tensura.damage.TensuraDamageHelper;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;

/**
 * The three kinds of magic of the pack, as the armor sees them: who cast, what it costs and what is a blow of magic. The cost of Tensura's
 * is an attribute of its own, so it is not here: see {@link ArmorPowers}.
 */
public final class MagicLink {
    private MagicLink() {}

    public static void register() {
        SkillEvents.ACTIVATE_SKILL.register((instance, caster, key, mode) -> {
            if (caster instanceof ServerPlayer player && instance.get().getSkill() instanceof Magic) ArmorPowers.cast(player);
            return EventResult.pass();
        });
        if (ModList.get().isLoaded("ars_nouveau")) Ars.register();
        if (ModList.get().isLoaded("irons_spellbooks")) Irons.register();
    }

    static boolean isMagic(DamageSource source) {
        return source.is(Tags.DamageTypes.IS_MAGIC) || TensuraDamageHelper.isTensuraMagic(source);
    }

    /** Asked once to see whether there is enough mana and once more to take it. */
    private static final class Ars {
        static void register() {
            NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, SpellCostCalcEvent.class, event -> {
                if (event.context.getUnwrappedCaster() instanceof ServerPlayer player) event.currentCost = (int) Math.ceil(event.currentCost * ArmorPowers.magicCost(player));
            });
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, SpellCastEvent.class, event -> {
                if (event.getEntity() instanceof ServerPlayer player) ArmorPowers.cast(player);
            });
        }
    }

    /** It looks for the whole cost before it asks anybody, so half of it is given back rather than never asked. */
    private static final class Irons {
        static void register() {
            NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, SpellOnCastEvent.class, event -> {
                if (!(event.getEntity() instanceof ServerPlayer player)) return;
                event.setManaCost((int) Math.ceil(event.getManaCost() * ArmorPowers.magicCost(player)));
                ArmorPowers.cast(player);
            });
        }
    }
}
