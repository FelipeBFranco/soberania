package io.github.felipebfranco.soberania.companheiros;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import io.github.felipebfranco.soberania.companheiros.entity.SunHit;
import io.github.felipebfranco.soberania.companheiros.temple.ArenaEvents;
import io.github.felipebfranco.soberania.companheiros.temple.TempleWater;
import io.github.felipebfranco.soberania.companheiros.wild.Meetings;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/** Tameable companions of the Soberania modpack: three mounts, three small pets and a guardian. */
@Mod(SoberaniaCompanheiros.MOD_ID)
public final class SoberaniaCompanheiros {
    public static final String MOD_ID = "soberania_companheiros";
    public static final Logger LOG = LogUtils.getLogger();

    public SoberaniaCompanheiros(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, CompanionConfig.SPEC);
        CompanionContent.register(modBus);
        NeoForge.EVENT_BUS.register(GuardianEvents.class);
        NeoForge.EVENT_BUS.register(CompanionCommand.class);
        NeoForge.EVENT_BUS.register(SunHit.Events.class);
        NeoForge.EVENT_BUS.register(ArenaEvents.class);
        NeoForge.EVENT_BUS.register(TempleWater.class);
        NeoForge.EVENT_BUS.register(Meetings.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
