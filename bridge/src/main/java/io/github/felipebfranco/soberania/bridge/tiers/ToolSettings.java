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
    final ModConfigSpec.DoubleValue areaHarder;
    final ModConfigSpec.DoubleValue areaAlways;
    final ModConfigSpec.IntValue senseRadius;
    final ModConfigSpec.IntValue senseSeconds;
    final ModConfigSpec.IntValue senseMost;
    final ModConfigSpec.DoubleValue shardDamage;
    final ModConfigSpec.DoubleValue shardRadius;
    final ModConfigSpec.IntValue shardMost;
    final ModConfigSpec.DoubleValue prisonSeconds;
    final ModConfigSpec.DoubleValue moreExperience;
    final ModConfigSpec.DoubleValue slashDamage;
    final ModConfigSpec.IntValue slashRange;
    final ModConfigSpec.DoubleValue judgementDamage;
    final ModConfigSpec.DoubleValue judgementRadius;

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
        areaHarder = builder.comment("Na área, um vizinho só quebra se for no máximo tantas vezes mais duro que o bloco da mira.").defineInRange("metais.ferramentas.area.vezes_mais_duro", 3.0, 1, 100);
        areaAlways = builder.comment("Até esta dureza ele quebra de qualquer jeito. Pedra tem 1,5, minério na ardósia 4,5 e obsidiana 50.").defineInRange("metais.ferramentas.area.dureza_livre", 5.0, 0, 100);
        senseRadius = builder.comment("A quantos blocos, para cada lado, o faro acha minério igual. O custo no servidor cresce com o cubo deste número.").defineInRange("metais.ferramentas.faro.raio", 8, 1, 16);
        senseSeconds = builder.comment("Por quantos segundos eles brilham.").defineInRange("metais.ferramentas.faro.segundos", 6, 1, 60);
        senseMost = builder.comment("Quantos brilham de uma vez, os mais perto primeiro.").defineInRange("metais.ferramentas.faro.maximo", 48, 1, 256);
        shardDamage = builder.comment("Que parte do dano do golpe cada estilhaço leva.").defineInRange("metais.ferramentas.estilhacos.dano", 0.25, 0, 5);
        shardRadius = builder.comment("A quantos blocos do alvo eles alcançam.").defineInRange("metais.ferramentas.estilhacos.raio", 3.0, 0.5, 16);
        shardMost = builder.comment("Quantos inimigos eles acertam, no máximo.").defineInRange("metais.ferramentas.estilhacos.maximo", 6, 1, 50);
        prisonSeconds = builder.comment("Por quantos segundos o alvo fica preso.").defineInRange("metais.ferramentas.prisao.segundos", 2.0, 0.1, 30);
        moreExperience = builder.comment("Por quanto multiplica a experiência dos blocos.").defineInRange("metais.ferramentas.experiencia.vezes", 2.0, 1, 100);
        slashDamage = builder.comment("Que parte do dano da espada o corte de luz leva.").defineInRange("metais.ferramentas.corte.dano", 0.5, 0, 10);
        slashRange = builder.comment("Quantos blocos ele voa.").defineInRange("metais.ferramentas.corte.alcance", 16, 2, 48);
        judgementDamage = builder.comment("Quantas vezes o dano da espada o Julgamento leva a cada inimigo.").defineInRange("metais.ferramentas.julgamento.dano", 1.0, 0, 20);
        judgementRadius = builder.comment("A quantos blocos de onde ela cai.").defineInRange("metais.ferramentas.julgamento.raio", 4.0, 1, 16);
    }
}
