package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.shadow.Ghosts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/** What is left for this player's own game to do about the shadows it walks through. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ClientGhosts {
    @Nullable private static Vec3 motion;

    private ClientGhosts() {}

    /** Some big creatures shove whoever is near in their own way, without asking. Whatever one of these does in its turn is undone. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTurn(EntityTickEvent.Pre event) {
        motion = null;
        if (!Ghosts.isAnyMine() || !event.getEntity().level().isClientSide() || !Ghosts.isMine(event.getEntity())) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) motion = player.getDeltaMovement();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTurnEnd(EntityTickEvent.Post event) {
        if (motion == null || !event.getEntity().level().isClientSide()) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && Ghosts.isMine(event.getEntity())) player.setDeltaMovement(motion);
        motion = null;
    }

    /** With the eyes inside one of them there would be nothing else to see. */
    public static boolean blinds(Entity entity, double x, double y, double z) {
        return Ghosts.isMine(entity) && Minecraft.getInstance().options.getCameraType().isFirstPerson() && entity.getBoundingBox().inflate(0.15).contains(x, y, z);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        Ghosts.receive(Set.of());
    }
}
