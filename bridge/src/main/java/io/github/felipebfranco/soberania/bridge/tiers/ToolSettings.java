package io.github.felipebfranco.soberania.bridge.tiers;

import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The part of {@code config/soberania_bridge-common.toml} about the powers of the tools: each can be turned off alone. */
public final class ToolSettings {
    final Map<ToolPower, ModConfigSpec.BooleanValue> on = new EnumMap<>(ToolPower.class);
    public final ModConfigSpec.DoubleValue engineLimit;
    final ModConfigSpec.IntValue engineBlocks;
    final ModConfigSpec.DoubleValue engineRest;
    final ModConfigSpec.IntValue fireSeconds;
    final ModConfigSpec.IntValue everyBlows;
    final ModConfigSpec.DoubleValue hammerDamage;
    final ModConfigSpec.DoubleValue hammerPierce;
    final ModConfigSpec.DoubleValue hammerThrow;

    public ToolSettings(ModConfigSpec.Builder builder) {
        for (ToolPower power : ToolPower.values()) on.put(power, builder.comment(power.words).define("metais.ferramentas." + power.id + ".ligado", true));
        engineLimit = builder.comment("Quanto o motor soma à velocidade de quebra quando está quente. 1 é o dobro da velocidade.").defineInRange("metais.ferramentas.motor.limite", 1.0, 0, 10);
        engineBlocks = builder.comment("Quantos blocos seguidos esquentam o motor por completo.").defineInRange("metais.ferramentas.motor.blocos", 25, 1, 1000);
        engineRest = builder.comment("Quantos segundos parado até o motor começar a esfriar. Depois ele leva dois segundos para apagar.").defineInRange("metais.ferramentas.motor.segundos_parado", 3.0, 0, 60);
        everyBlows = builder.comment("De quantos em quantos golpes acertados vem o golpe especial da espada, em qualquer dos três metais.").defineInRange("metais.ferramentas.golpes_para_o_especial", 4, 1, 100);
        fireSeconds = builder.comment("Por quantos segundos o alvo queima.").defineInRange("metais.ferramentas.incendeia.segundos", 5, 1, 60);
        hammerDamage = builder.comment("Por quanto o golpe de martelo multiplica o dano.").defineInRange("metais.ferramentas.martelo.dano", 2.0, 1, 10);
        hammerPierce = builder.comment("Que parte da proteção da armadura ele ignora: 0 nenhuma, 1 toda.").defineInRange("metais.ferramentas.martelo.fura_armadura", 0.5, 0, 1);
        hammerThrow = builder.comment("Com que força ele arremessa o alvo. 0 não arremessa.").defineInRange("metais.ferramentas.martelo.arremesso", 1.5, 0, 5);
    }
}
