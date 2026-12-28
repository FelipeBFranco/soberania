package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.MissionBoardPayload.Entry;
import io.github.felipebfranco.soberania.bridge.network.MissionBoardPayload.Line;
import io.github.felipebfranco.soberania.bridge.npc.NpcTexts;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** The missions this player carries, as the server last told, ready to be read. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ClientMissions {
    /** Comes with no key: every good one is taken, and whoever wants it chooses. */
    private static final KeyMapping TOGGLE = new KeyMapping("key.soberania_bridge.missoes", GLFW.GLFW_KEY_UNKNOWN, "key.categories.soberania_bridge");

    record Task(String text, int done, int amount) {
        boolean isDone() {
            return done >= amount;
        }
    }

    /**
     * @param cameAt    when it was taken, in the clock of the screen
     * @param changedAt the last time it moved
     */
    record Shown(String id, String title, String where, List<Task> tasks, boolean complete, int done, int amount, long cameAt, long changedAt) {}

    private static List<Shown> shown = List.of();

    private ClientMissions() {}

    static List<Shown> shown() {
        return shown;
    }

    public static void receive(List<Entry> entries) {
        long now = Util.getMillis();
        List<Shown> next = new ArrayList<>();
        for (Entry entry : entries) {
            List<Task> tasks = new ArrayList<>();
            int done = 0, amount = 0;
            for (Line line : entry.lines()) {
                tasks.add(new Task(NpcTexts.read(line.text().getString()), line.done(), line.amount()));
                done += line.done();
                amount += line.amount();
            }
            Shown before = null;
            for (Shown old : shown) if (old.id.equals(entry.id())) before = old;
            boolean same = before != null && before.tasks.equals(tasks);
            next.add(new Shown(entry.id(), NpcTexts.read(entry.title().getString()), NpcTexts.read(entry.where().getString()), tasks, entry.isComplete(), done, amount,
                before == null ? now : before.cameAt, same ? before.changedAt : now));
        }
        shown = List.copyOf(next);
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (TOGGLE.consumeClick()) {
            boolean on = !BridgeConfig.MISSION_HUD.get();
            BridgeConfig.MISSION_HUD.set(on);
            BridgeConfig.MISSION_HUD.save();
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(Component.translatable(on ? "soberania_bridge.missao.painel_ligado" : "soberania_bridge.missao.painel_desligado"), true);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        shown = List.of();
    }
}
