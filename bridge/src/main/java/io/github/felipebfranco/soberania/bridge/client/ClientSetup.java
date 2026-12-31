package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.felipebfranco.soberania.bridge.nations.NationCoin;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SoberaniaContent.NPC.get(), NpcRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DharmaWheels.MODEL, DharmaWheelModel::createLayer);
        EmperorModel.register(event);
    }

    /** Also runs again when the resources are reloaded. */
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        DharmaWheelModel wheel = new DharmaWheelModel(event.getContext().bakeLayer(DharmaWheels.MODEL));
        DharmaWheels.setHudWheel(wheel);
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new DharmaWheelLayer(renderer, wheel));
        }
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "adaptation"), DharmaWheels::drawHud);
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "passage"), PassageScenes::drawVeil);
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "legion"), LegionHud::draw);
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "missions"), MissionHud::draw);
    }

    /** The coin is drawn in grey and takes the color of its nation. */
    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            NationCoin coin = stack.get(SoberaniaContent.COIN_OF.get());
            return layer == 0 && coin != null ? 0xFF000000 | coin.color() : -1;
        }, SoberaniaContent.NATION_COIN.get());
    }
}
