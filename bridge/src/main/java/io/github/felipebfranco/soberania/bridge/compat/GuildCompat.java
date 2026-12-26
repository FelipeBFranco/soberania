package io.github.felipebfranco.soberania.bridge.compat;

import com.tensura_guild.data.GuildMemberService;
import com.tensura_guild.data.GuildTaskDefinitions;
import com.tensura_guild.data.GuildTaskService;
import com.tensura_guild.dialogue.GuildDialogue;
import com.tensura_guild.network.OpenDialoguePayload;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.GuildTasksPayload;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything that touches Tensura Guild. The inner classes load only when the mod is there. */
public final class GuildCompat {
    private static final boolean PRESENT = ModList.get().isLoaded("tensura_guild");

    private GuildCompat() {}

    /** Opens the guild menu (shop and contract board) with one of our NPCs as the speaker. */
    public static boolean openBoard(ServerPlayer player, Entity npc) {
        return PRESENT && attempt("open the contract board", () -> Guild.openBoard(player, npc));
    }

    public static boolean register(ServerPlayer player, Entity npc) {
        return PRESENT && attempt("register a member", () -> Guild.register(player));
    }

    public static void sendTasks(ServerPlayer player) {
        // The host of a single player or LAN world shares memory with the server and already has them.
        if (PRESENT && !player.connection.getConnection().isMemoryConnection()) attempt("send contracts", () -> Guild.sendTasks(player));
    }

    public static void receive(CompoundTag tasks) {
        if (PRESENT) attempt("receive contracts", () -> Guild.receive(tasks));
    }

    private interface Step {
        void run() throws Exception;
    }

    private static boolean attempt(String what, Step step) {
        try {
            step.run();
            return true;
        } catch (Exception | LinkageError e) {
            SoberaniaBridge.LOG.error("Tensura Guild: could not {}", what, e);
            return false;
        }
    }

    private static final class Guild {
        private static final ResourceLocation MENU = ResourceLocation.fromNamespaceAndPath("tensura_guild", "yuuki_guild_menu");

        static void openBoard(ServerPlayer player, Entity npc) {
            GuildTaskService.syncToPlayer(player);
            GuildDialogue line = new GuildDialogue(List.of(new GuildDialogue.Line(npc.getName().getString(), "Veio atrás de serviço?", false, false)));
            PacketDistributor.sendToPlayer(player, new OpenDialoguePayload(MENU, npc.getId(), line));
        }

        static void register(ServerPlayer player) {
            GuildMemberService.ensureRegistered(player);
            player.sendSystemMessage(Component.literal("Você está no livro de registros da guilda."));
        }

        private static Field tasksField() throws NoSuchFieldException {
            Field field = GuildTaskDefinitions.class.getDeclaredField("TASKS");
            field.setAccessible(true);
            return field;
        }

        @SuppressWarnings("unchecked")
        static void sendTasks(ServerPlayer player) throws ReflectiveOperationException {
            Map<ResourceLocation, GuildTaskDefinitions.GuildTaskDefinition> tasks =
                (Map<ResourceLocation, GuildTaskDefinitions.GuildTaskDefinition>) tasksField().get(null);
            CompoundTag tag = new CompoundTag();
            tasks.forEach((id, task) -> GuildTaskDefinitions.GuildTaskDefinition.CODEC.encodeStart(NbtOps.INSTANCE, task)
                .resultOrPartial(error -> SoberaniaBridge.LOG.warn("Contract {}: {}", id, error))
                .ifPresent(encoded -> tag.put(id.toString(), encoded)));
            PacketDistributor.sendToPlayer(player, new GuildTasksPayload(tag));
        }

        static void receive(CompoundTag tag) throws ReflectiveOperationException {
            Map<ResourceLocation, GuildTaskDefinitions.GuildTaskDefinition> tasks = new LinkedHashMap<>();
            for (String id : tag.getAllKeys()) {
                GuildTaskDefinitions.GuildTaskDefinition.CODEC.parse(NbtOps.INSTANCE, tag.get(id))
                    .resultOrPartial(error -> SoberaniaBridge.LOG.warn("Contract {}: {}", id, error))
                    .ifPresent(task -> tasks.put(ResourceLocation.parse(id), task));
            }
            tasksField().set(null, tasks);
            SoberaniaBridge.LOG.info("{} guild contracts received from the server", tasks.size());
        }
    }
}
