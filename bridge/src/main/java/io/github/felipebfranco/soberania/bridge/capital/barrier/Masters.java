package io.github.felipebfranco.soberania.bridge.capital.barrier;

import io.github.felipebfranco.soberania.bridge.shadow.Legions;
import io.github.manasmods.tensura.entity.template.subclass.ILivingPartEntity;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Whether a player is behind a creature: tamed, named, summoned, raised as a shadow, or belonging to one that is. The player may be away. */
public final class Masters {
    private static final int MOST = 12;
    /** How the mods that follow none of the game's ways call it. */
    private static final String[] NAMES = {"getOwnerUUID", "getSummonerUUID", "getLeaderUUID", "getOwner", "getSummoner", "getLeader"};
    private static final ClassValue<List<Method>> OTHER_WAYS = new ClassValue<>() {
        @Override
        protected List<Method> computeValue(Class<?> type) {
            List<Method> found = new ArrayList<>();
            for (String name : NAMES) {
                try {
                    Method method = type.getMethod(name);
                    Class<?> given = method.getReturnType();
                    if (!method.getDeclaringClass().getName().startsWith("net.minecraft.")
                        && (given == UUID.class || given == Optional.class || Entity.class.isAssignableFrom(given))) found.add(method);
                } catch (NoSuchMethodException | LinkageError ignored) {
                    // Most creatures have none of them.
                }
            }
            return List.copyOf(found);
        }
    };
    /** Players this server has seen, found on the disk once. */
    private static final Set<UUID> PLAYERS = new HashSet<>();

    private Masters() {}

    static void clear() {
        PLAYERS.clear();
    }

    public static boolean leadToPlayer(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        Set<UUID> seen = new HashSet<>();
        Deque<Entity> open = new ArrayDeque<>();
        open.add(entity);
        seen.add(entity.getUUID());
        while (!open.isEmpty() && seen.size() <= MOST) {
            Entity one = open.poll();
            if (Legions.isShadow(one)) return true;
            for (Object master : above(one)) {
                Entity body = master instanceof Entity known ? known : find(level.getServer(), (UUID) master);
                if (body instanceof Player || body == null && isPlayer(level.getServer(), (UUID) master)) return true;
                if (body != null && seen.add(body.getUUID())) open.add(body);
            }
        }
        return false;
    }

    /** Everyone right above it, as a body or, when it may not be here, as an id. */
    private static List<Object> above(Entity entity) {
        List<Object> all = new ArrayList<>(4);
        if (entity instanceof TraceableEntity traceable) add(all, traceable.getOwner());
        if (entity instanceof OwnableEntity pet) add(all, pet.getOwnerUUID());
        if (entity instanceof ILivingPartEntity part) add(all, part.getHead());
        if (entity instanceof LivingEntity living) {
            IExistence existence = TensuraStorages.getExistenceFrom(living);
            if (existence != null) {
                add(all, existence.getPermanentOwner());
                add(all, existence.getSummoner());
                add(all, existence.getTemporaryOwner());
            }
        }
        for (Method way : OTHER_WAYS.get(entity.getClass())) {
            try {
                Object master = way.invoke(entity);
                add(all, master instanceof Optional<?> maybe ? maybe.orElse(null) : master);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // A mod that cannot say whose it is says nobody's.
            }
        }
        return all;
    }

    private static void add(List<Object> all, @Nullable Object master) {
        if (master instanceof Entity || master instanceof UUID) all.add(master);
    }

    @Nullable
    private static Entity find(MinecraftServer server, UUID id) {
        Entity player = server.getPlayerList().getPlayer(id);
        if (player != null) return player;
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null) return entity;
        }
        return null;
    }

    private static boolean isPlayer(MinecraftServer server, UUID id) {
        if (PLAYERS.contains(id)) return true;
        if (!Files.exists(server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(id + ".dat"))) return false;
        return PLAYERS.add(id);
    }
}
