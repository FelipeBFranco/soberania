package io.github.felipebfranco.soberania.companheiros.client;

import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import io.github.felipebfranco.soberania.companheiros.entity.Species;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = SoberaniaCompanheiros.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (Species species : Species.values()) {
            event.registerEntityRenderer(CompanionContent.type(species).get(), context -> new CompanionRenderer(context, species));
        }
        event.registerEntityRenderer(CompanionContent.BLADE.get(), BladeRenderer::new);
        event.registerEntityRenderer(CompanionContent.BOSS.get(), BossRenderer::new);
        event.registerEntityRenderer(CompanionContent.MARK.get(), MarkRenderer::new);
        event.registerEntityRenderer(CompanionContent.ORB.get(), OrbRenderer::new);
        event.registerEntityRenderer(CompanionContent.SHIELD.get(), ShieldRenderer::new);
    }
}
