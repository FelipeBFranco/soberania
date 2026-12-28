package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import io.github.felipebfranco.soberania.companheiros.compat.GuildCompat;
import io.github.felipebfranco.soberania.companheiros.compat.TeamsCompat;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Who a tamed companion must never hurt. */
public final class Allies {
    private static final boolean TEAMS = ModList.get().isLoaded("ftbteams"), GUILD = ModList.get().isLoaded("tensura_guild");
    /** Villagers, colonists and the people of the capital: spared whoever they are. */
    private static final TagKey<EntityType<?>> SPARED = TagKey.create(Registries.ENTITY_TYPE, SoberaniaCompanheiros.id("poupados"));

    private Allies() {}

    /**
     * The peaceful people, the owner, their team, their guild group, and whatever belongs to any of them: animals, subjects and summons
     * of Tensura, shadows of the Tamer. Also players the owner is not allowed to fight, and what is theirs.
     */
    public static boolean isFriend(@Nullable UUID ownerId, @Nullable LivingEntity owner, Entity target) {
        if (target.getType().is(SPARED)) return true;
        if (ownerId == null) return false;
        UUID master = Masters.behind(target);
        if (master != null && sameSide(ownerId, master)) return true;
        if (owner != null && owner.isAlliedTo(target)) return true;
        if (master == null) return false;
        Player other = target instanceof Player player ? player : target.level().getPlayerByUUID(master);
        return other == null || !(owner instanceof Player player) || !player.canHarmPlayer(other);
    }

    /** Whether what this one does is done for the owner's side. */
    static boolean isFrom(UUID ownerId, @Nullable Entity author) {
        UUID master = Masters.behind(author);
        return master != null && sameSide(ownerId, master);
    }

    private static boolean sameSide(UUID owner, UUID other) {
        return owner.equals(other) || TEAMS && (TeamsCompat.sameTeam(owner, other) || TeamsCompat.allied(owner, other) || TeamsCompat.allied(other, owner))
            || GUILD && GuildCompat.sameParty(owner, other);
    }
}
