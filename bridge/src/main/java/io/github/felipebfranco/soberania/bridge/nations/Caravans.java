package io.github.felipebfranco.soberania.bridge.nations;

import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.nations.core.Route;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lets the loads of a treaty be seen: a driver and two llamas walk up to the Town Hall when there is something to load or to
 * collect, and leave when the business is done. The goods are only in {@link Route}; losing the llamas loses nothing.
 */
public final class Caravans {
    static final ResourceLocation DRIVER = ResourceLocation.fromNamespaceAndPath("soberania", "caravaneiro");
    private static final String TAG = "soberania_caravana";
    private static final String TAG_TARGET = "soberania_destino";
    private static final String TAG_TRIES = "soberania_tentativas";
    private static final int SEARCH = 64;
    private static final int FIRST_SEEN = 28;
    private static final int LLAMAS = 2;
    /** Looked at every five seconds: a minute to walk 28 blocks, and then it is simply there. */
    private static final int MOST_TRIES = 12;
    private static final double PACE = 0.28;

    private Caravans() {}

    static void keep(ServerLevel level, NationData data, Nation colony, BlockPos hall) {
        Set<Integer> expected = new HashSet<>();
        for (Route route : data.diplomacy.routes) {
            if (route.colony == colony.id && (route.state == Route.State.RESERVED || route.state == Route.State.DELIVERED)) expected.add(route.nation);
        }
        AABB around = new AABB(hall).inflate(SEARCH);
        List<Llama> llamas = level.getEntitiesOfClass(Llama.class, around, llama -> llama.getTags().contains(TAG));
        for (SoberaniaNpc driver : level.getEntitiesOfClass(SoberaniaNpc.class, around, n -> n.host() == colony.id && n.npcId().equals(DRIVER))) {
            if (expected.remove(driver.nation())) walk(level, driver, llamas);
            else {
                llamas.stream().filter(llama -> llama.getLeashHolder() == driver).forEach(Caravans::dismiss);
                driver.discard();
            }
        }
        for (Llama llama : llamas) if (!llama.isRemoved() && !(llama.getLeashHolder() instanceof SoberaniaNpc)) dismiss(llama);
        for (int from : expected) {
            Nation nation = data.world.nations.get(from);
            if (nation != null) arrive(level, nation, colony, hall);
        }
    }

    private static void arrive(ServerLevel level, Nation nation, Nation colony, BlockPos hall) {
        BlockPos target = Envoys.spot(level, hall);
        SoberaniaNpc driver = target == null ? null : SoberaniaContent.NPC.get().create(level);
        if (driver == null) return;
        double length = Math.max(1, Math.hypot(nation.x - hall.getX(), nation.z - hall.getZ()));
        BlockPos start = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            hall.offset((int) ((nation.x - hall.getX()) / length * FIRST_SEEN), 0, (int) ((nation.z - hall.getZ()) / length * FIRST_SEEN)));
        // From the right side of the map if the way is open; otherwise it is already at the door.
        if (!level.isPositionEntityTicking(start) || !level.getFluidState(start.below()).isEmpty() || Math.abs(start.getY() - hall.getY()) > 12) start = target;
        driver.represent(DRIVER, nation.id, colony.id, "Caravana de " + nation.name);
        driver.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(PACE);
        driver.getPersistentData().putLong(TAG_TARGET, target.asLong());
        driver.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0, 0);
        driver.finalizeSpawn(level, level.getCurrentDifficultyAt(start), MobSpawnType.EVENT, null);
        level.addFreshEntity(driver);
        for (int i = 0; i < LLAMAS; i++) {
            Llama llama = EntityType.LLAMA.create(level);
            if (llama == null) continue;
            llama.moveTo(start.getX() + 0.5 + i, start.getY(), start.getZ() + 1.5, 0, 0);
            llama.setTamed(true);
            llama.setChest(true);
            llama.setBodyArmorItem(new ItemStack(i == 0 ? Items.RED_CARPET : Items.YELLOW_CARPET));
            llama.setPersistenceRequired();
            llama.setInvulnerable(true);
            llama.addTag(TAG);
            level.addFreshEntity(llama);
            llama.setLeashedTo(driver, true);
        }
        walk(level, driver, List.of());
    }

    private static void walk(ServerLevel level, SoberaniaNpc driver, List<Llama> llamas) {
        BlockPos target = BlockPos.of(driver.getPersistentData().getLong(TAG_TARGET));
        if (driver.blockPosition().closerThan(target, 3)) return;
        int tries = driver.getPersistentData().getInt(TAG_TRIES) + 1;
        driver.getPersistentData().putInt(TAG_TRIES, tries);
        if (tries <= MOST_TRIES) {
            driver.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1);
            return;
        }
        llamas.stream().filter(llama -> llama.getLeashHolder() == driver).forEach(llama -> llama.teleportTo(target.getX() + 1.5, target.getY(), target.getZ() + 0.5));
        driver.getNavigation().stop();
        driver.teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
    }

    private static void dismiss(Llama llama) {
        // Without the lead, or it would be left on the ground.
        if (llama.isLeashed()) llama.dropLeash(true, false);
        llama.discard();
    }

    /** The llamas belong to the caravan: nobody rides them, opens their chests or takes the lead. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (target.getTags().contains(TAG)) event.setCanceled(true);
    }
}
