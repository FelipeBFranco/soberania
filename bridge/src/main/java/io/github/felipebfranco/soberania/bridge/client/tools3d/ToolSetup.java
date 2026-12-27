package io.github.felipebfranco.soberania.bridge.client.tools3d;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.tiers.TierContent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Hands the weapons and tools of the kingdom's metals over to {@link ToolRenderer}. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ToolSetup {
    private static final String NAMESPACE = "soberania";
    private static final List<String> TOOLS = names();

    private ToolSetup() {}

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("cetro_da_coroa"));
        for (String metal : List.of("stiflerita", "velarita", "soberanio"))
            for (String tool : List.of("espada", "picareta", "machado", "pa", "enxada", "paxel")) names.add(tool + "_de_" + metal);
        return names;
    }

    static void eachTool(BiConsumer<String, Item> action) {
        for (String name : TOOLS) BuiltInRegistries.ITEM.getOptional(id(name)).ifPresent(item -> action.accept(name, item));
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(NAMESPACE, name);
    }

    @SubscribeEvent
    public static void onRegisterExtensions(RegisterClientExtensionsEvent event) {
        IClientItemExtensions drawn = new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return ToolRenderer.INSTANCE;
            }
        };
        eachTool((name, item) -> event.registerItem(drawn, item));
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(ToolRenderer.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TierContent.EFFECT.get(), EffectRenderer::new);
    }

    @SubscribeEvent
    public static void onModifyModels(ModelEvent.ModifyBakingResult event) {
        for (String name : TOOLS) event.getModels().computeIfPresent(ModelResourceLocation.inventory(id(name)), (where, icon) -> new ToolModel(icon));
    }
}
