package io.github.felipebfranco.soberania.bridge.dungeon;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/**
 * Creatures that come out of a spawner inside the dungeons of two structure tags are born with more health and damage.
 * It runs once per creature, when it is born, and never looks for a structure outside the chunk it is in.
 */
public final class DungeonStrength {
    private static final TagKey<Structure> HARD = tag("dificeis");
    private static final TagKey<Structure> COLOSSAL = tag("colossais");
    private static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "masmorra");

    private DungeonStrength() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onSpawn(FinalizeSpawnEvent event) {
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.SPAWNER && type != MobSpawnType.TRIAL_SPAWNER) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        StructureManager structures = level.structureManager();
        if (!structures.hasAnyStructureAt(pos)) return;
        double bonus;
        if (structures.getStructureWithPieceAt(pos, COLOSSAL).isValid()) bonus = BridgeConfig.DUNGEON_COLOSSAL.get();
        else if (structures.getStructureWithPieceAt(pos, HARD).isValid()) bonus = BridgeConfig.DUNGEON_HARD.get();
        else return;
        if (bonus > 0) strengthen(event.getEntity(), bonus);
    }

    /** The Lost Castle's map trade looks for the castle on the main thread, and froze the server for almost two seconds. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTrades(VillagerTradesEvent event) {
        if (BridgeConfig.CASTLE_MAP.get()) return;
        // Some mods hand over lists that cannot be changed: only the list that has the map is touched, and the castle has just added to it.
        for (List<VillagerTrades.ItemListing> trades : event.getTrades().values())
            if (trades.stream().anyMatch(DungeonStrength::isCastleMap)) trades.removeIf(DungeonStrength::isCastleMap);
    }

    private static boolean isCastleMap(VillagerTrades.ItemListing trade) {
        return trade.getClass().getName().startsWith("com.teamremastered.tlc.");
    }

    /** The damage grows by half of what the health does: a longer fight, not a fight decided by one blow. */
    private static void strengthen(Mob mob, double bonus) {
        add(mob, Attributes.MAX_HEALTH, bonus);
        add(mob, Attributes.ATTACK_DAMAGE, bonus / 2);
        mob.setHealth(mob.getMaxHealth());
    }

    private static void add(Mob mob, Holder<Attribute> attribute, double amount) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) instance.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static TagKey<Structure> tag(String name) {
        return TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("soberania", "masmorras/" + name));
    }
}
