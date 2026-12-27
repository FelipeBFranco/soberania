package io.github.felipebfranco.soberania.bridge.compat;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.manasmods.tensura.world.TensuraGameRules;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Learning an ability takes nothing from anybody: no magicules, aura or soul energy, neither the current ones nor the maximum. What it takes
 * to deserve one, and what it costs to use, stay as they are. Most of it is a rule or a setting of each mod; the few prices written into
 * their code are undone by the mixins that ask {@link #isOn()}.
 */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID)
public final class FreeLearning {
    private static final Logger LOGGER = LoggerFactory.getLogger(FreeLearning.class);

    /** Mysticism's own rule. Without it, a refused unique ability would even give maximum magicules back that nobody had paid. */
    private static final String SOUL_ENERGY_RULE = "uniqueSECost";

    private FreeLearning() {}

    public static boolean isOn() {
        return BridgeConfig.LEARN_FOR_FREE.get();
    }

    /**
     * An endless price is how a mod says that an ability cannot be had this way. Endless times nothing is not a number, which no comparison
     * refuses, and it would be written over the magicules of whoever learned it.
     */
    public static double price(double worked) {
        return Double.isNaN(worked) ? Double.POSITIVE_INFINITY : worked;
    }

    /** The rules are saved with the world, so the worlds that already exist need it too. */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!isOn()) return;
        MinecraftServer server = event.getServer();
        GameRules rules = server.getGameRules();
        if (rules.getInt(TensuraGameRules.MP_SKILL_COST) != 0) {
            rules.getRule(TensuraGameRules.MP_SKILL_COST).set(0, server);
            LOGGER.info("Learning abilities is free: mpSkillCost is now 0");
        }
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key, GameRules.Type<GameRules.BooleanValue> type) {
                if (!key.getId().equals(SOUL_ENERGY_RULE) || !rules.getBoolean(key)) return;
                rules.getRule(key).set(false, server);
                LOGGER.info("Learning abilities is free: {} is now false", SOUL_ENERGY_RULE);
            }
        });
    }
}
