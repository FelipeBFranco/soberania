package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.adaptability.Place;
import io.github.felipebfranco.soberania.bridge.adaptability.Surroundings;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Walking in lava is no use without seeing where: whoever is adapted sees some blocks ahead in it. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class SurroundingsView {
    private static final float LAVA_SIGHT = 28;

    private SurroundingsView() {}

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.LAVA || !Surroundings.isAdapted(event.getCamera().getEntity(), Place.LAVA)) return;
        event.setNearPlaneDistance(0);
        event.setFarPlaneDistance(LAVA_SIGHT);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        Surroundings.onClientTold(0);
    }
}
