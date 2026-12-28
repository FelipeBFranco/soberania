package io.github.felipebfranco.soberania.bridge.compat;

import com.tensura_guild.data.DwarfTaskData;
import com.tensura_guild.data.DwarfTaskDefinitions;
import com.tensura_guild.data.GuildTaskBoardData;
import com.tensura_guild.data.GuildTaskDefinitions;
import com.tensura_guild.registry.GuildAttachments;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.MissionBoardPayload.Entry;
import io.github.felipebfranco.soberania.bridge.network.MissionBoardPayload.Line;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

import java.util.List;
import java.util.function.Predicate;

/** The papers taken from the guild's board, and what a dwarf asked for. Only read here: who counts and pays is the guild's own mod. */
public final class GuildMissions {
    private static boolean present = ModList.get().isLoaded("tensura_guild");

    private GuildMissions() {}

    public static void collect(ServerPlayer player, List<Entry> into) {
        if (!present || !BridgeConfig.MISSION_GUILD.get()) return;
        try {
            Guild.collect(player, into);
        } catch (RuntimeException | LinkageError e) {
            // Not a published API. Without it the panel still shows ours.
            present = false;
            SoberaniaBridge.LOG.error("Tensura Guild: could not read the accepted contracts", e);
        }
    }

    private static final class Guild {
        static void collect(ServerPlayer player, List<Entry> into) {
            GuildTaskBoardData board = player.getExistingData(GuildAttachments.GUILD_TASK_BOARD.get()).orElse(GuildTaskBoardData.EMPTY);
            if (board.hasActiveTask()) {
                for (GuildTaskBoardData.ActiveTask active : board.activeTasks()) {
                    GuildTaskDefinitions.get(active.taskId()).ifPresent(task -> {
                        boolean things = task.isItemTask();
                        int amount = things ? task.requiredCount() : active.requiredCountOrDefault(task.requiredCount());
                        int done = things ? count(player, stack -> matches(stack, task)) : active.taskProgress();
                        into.add(new Entry("guilda/" + active.taskId(), Component.translatable(task.titleKey()), Component.translatable("soberania_bridge.missao.guilda"),
                            List.of(new Line(Component.translatable(things ? "soberania_bridge.missao.juntar" : task.isVisitStructureTask() ? "soberania_bridge.missao.investigar"
                                : "soberania_bridge.missao.abater"), Math.min(done, amount), amount))));
                    });
                }
            }
            DwarfTaskData asked = player.getExistingData(GuildAttachments.DWARF_TASK.get()).orElse(DwarfTaskData.EMPTY);
            if (!asked.hasActiveTask()) return;
            asked.taskId().flatMap(DwarfTaskDefinitions::get).ifPresent(task -> {
                int amount = asked.requiredCountOrDefault(task.requiredCount());
                int done = task.hasRequiredItemSet() ? (int) task.requiredItems().stream().filter(id -> count(player, stack -> stack.is(item(id))) > 0).count()
                    : count(player, stack -> stack.is(item(task.requiredItem())));
                into.add(new Entry("anao/" + asked.taskId().get(), Component.translatable(task.titleKey()), Component.translatable("soberania_bridge.missao.anao"),
                    List.of(new Line(Component.translatable("soberania_bridge.missao.juntar"), Math.min(done, amount), amount))));
            });
        }

        private static Item item(ResourceLocation id) {
            return BuiltInRegistries.ITEM.get(id);
        }

        private static boolean matches(ItemStack stack, GuildTaskDefinitions.GuildTaskDefinition task) {
            if (task.requiredItem().isPresent() && item(task.requiredItem().get()) != Items.AIR && stack.is(item(task.requiredItem().get()))) return true;
            return task.requiredItemTag().isPresent() && stack.is(TagKey.create(Registries.ITEM, task.requiredItemTag().get()));
        }

        private static int count(ServerPlayer player, Predicate<ItemStack> wanted) {
            int count = 0;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (!stack.isEmpty() && wanted.test(stack)) count += stack.getCount();
            }
            return count;
        }
    }
}
