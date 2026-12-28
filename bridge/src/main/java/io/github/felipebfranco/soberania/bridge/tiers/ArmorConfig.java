package io.github.felipebfranco.soberania.bridge.tiers;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** The numbers of the armor's powers, in the bridge's own config, under {@code metais.armadura}. */
public final class ArmorConfig {
    static IntValue BOSS_LIFE;
    static IntValue EMBER_SECONDS;
    static DoubleValue CHARGE_DEALT, CHARGE_TAKEN;
    static IntValue CHARGE_LASTS;
    static IntValue BOILER_SECONDS;
    static DoubleValue BOILER_STRENGTH, BOILER_SPEED;
    static DoubleValue TRAMPLE_DAMAGE, TRAMPLE_THROW;
    static DoubleValue SHOCK_PER_BLOCK, SHOCK_MOST, SHOCK_RADIUS;
    static IntValue SHOCK_FALL;
    static DoubleValue CHARGE_CAST;
    static IntValue RESONANCE_SECONDS;
    static DoubleValue MAGIC_POWER, MAGIC_COST;
    static DoubleValue SHOT_DAMAGE, SHOT_REACH;
    static IntValue SHOT_TICKS;
    static IntValue SHIELD_REST;
    static DoubleValue SHIELD_DAMAGE;
    static DoubleValue STEP_REACH, STEP_DAMAGE, STEP_RADIUS;
    static IntValue STEP_REST;
    static DoubleValue AURA_REACH;
    static IntValue CROWN_SECONDS;
    static DoubleValue CROWN_STRENGTH, CROWN_GUARD, KNEEL_REACH;
    static IntValue DECREE_REST;
    static DoubleValue DECREE_LIFE, DECREE_DAMAGE, DECREE_RADIUS;

    private ArmorConfig() {}

    public static void define(ModConfigSpec.Builder builder) {
        ArmorPower.define(builder);
        BOSS_LIFE = builder.comment("Com esta vida máxima ou mais, a criatura conta como chefe: não é arremessada nem presa pelos poderes dos metais. As da tag c:bosses sempre contam.")
            .defineInRange("metais.vida_de_chefe", 500, 20, 1000000);
        EMBER_SECONDS = number(builder, "brasa_segundos", "Quantos segundos queima quem bate de perto.", 5, 1, 60);
        CHARGE_DEALT = real(builder, "medidor_ao_bater", "Quanto o medidor (de 0 a 100) enche a cada golpe dado.", 6, 0, 100);
        CHARGE_TAKEN = real(builder, "medidor_ao_apanhar", "E a cada golpe recebido.", 9, 0, 100);
        CHARGE_LASTS = number(builder, "medidor_dura_segundos", "Quantos segundos o medidor espera sem luta antes de começar a esvaziar.", 12, 1, 600);
        BOILER_SECONDS = number(builder, "caldeira_segundos", "Quanto dura a sobrecarga.", 10, 1, 120);
        BOILER_STRENGTH = real(builder, "caldeira_forca", "Quanto o dano sobe na sobrecarga: 0,3 é 30% a mais.", 0.3, 0, 5);
        BOILER_SPEED = real(builder, "caldeira_velocidade", "O mesmo para a velocidade de andar.", 0.25, 0, 2);
        TRAMPLE_DAMAGE = real(builder, "atropelo_dano", "Dano de quem é atropelado na corrida. Sobe 50% a cada nível de metal.", 10, 0, 1000);
        TRAMPLE_THROW = real(builder, "atropelo_arremesso", "Com que força é jogado longe.", 1.3, 0, 5);
        SHOCK_FALL = number(builder, "onda_queda_minima", "De quantos blocos é preciso cair para soltar a onda de choque.", 4, 2, 100);
        SHOCK_PER_BLOCK = real(builder, "onda_dano_por_bloco", "Dano da onda por bloco de queda. Sobe 50% a cada nível de metal.", 1.5, 0, 100);
        SHOCK_MOST = real(builder, "onda_dano_maximo", "O máximo dela, antes do nível.", 30, 0, 1000);
        SHOCK_RADIUS = real(builder, "onda_raio", "Até quantos blocos ela alcança, na queda mais alta.", 7, 1, 32);
        CHARGE_CAST = real(builder, "medidor_ao_usar_magia", "Quanto o medidor enche a cada magia, da Velarita em diante.", 10, 0, 100);
        RESONANCE_SECONDS = number(builder, "ressonancia_segundos", "Quanto dura a ressonância.", 10, 1, 120);
        MAGIC_POWER = real(builder, "ressonancia_magia", "Quanto o dano de magia sobe nela: 0,5 é 50% a mais. Vale para Tensura, Ars Nouveau e Iron's Spells.", 0.5, 0, 5);
        MAGIC_COST = real(builder, "ressonancia_custo", "Que parte do custo da magia se paga nela.", 0.5, 0, 1);
        SHOT_DAMAGE = real(builder, "cristal_dano", "Dano de cada cristal que atira sozinho. Sobe 50% a cada nível de metal.", 6, 0, 1000);
        SHOT_REACH = real(builder, "cristal_alcance", "Até quantos blocos eles alcançam.", 12, 2, 48);
        SHOT_TICKS = number(builder, "cristal_intervalo", "De quantos em quantos tiques sai um. São 20 por segundo.", 10, 2, 200);
        SHIELD_REST = number(builder, "escudo_espera_segundos", "Quanto o escudo de cristal demora para voltar.", 20, 1, 3600);
        SHIELD_DAMAGE = real(builder, "escudo_estilhacos", "Dano dos estilhaços que ele devolve. Sobe 50% a cada nível de metal.", 8, 0, 1000);
        STEP_REACH = real(builder, "passo_alcance", "Até quantos blocos leva o passo de cristal.", 12, 2, 64);
        STEP_REST = number(builder, "passo_espera_segundos", "Quanto demora para poder dar outro.", 5, 0, 600);
        STEP_DAMAGE = real(builder, "passo_dano", "Dano do cristal que fica para trás. Sobe 50% a cada nível de metal.", 10, 0, 1000);
        STEP_RADIUS = real(builder, "passo_raio", "Até quantos blocos ele alcança.", 3, 1, 16);
        AURA_REACH = real(builder, "aura_alcance", "Até quantos blocos vai a aura do Soberânio.", 16, 1, 64);
        CROWN_SECONDS = number(builder, "coroacao_segundos", "Quanto dura a coroação.", 15, 1, 120);
        CROWN_STRENGTH = real(builder, "coroacao_forca", "Quanto o dano sobe nela: 0,5 é 50% a mais. Fica no lugar da força da caldeira, não por cima.", 0.5, 0, 5);
        CROWN_GUARD = real(builder, "coroacao_resistencia", "Que parte de cada golpe recebido ela segura: 0,4 é 40%.", 0.4, 0, 1);
        KNEEL_REACH = real(builder, "coroacao_joelhos_alcance", "Até quantos blocos os inimigos comuns se ajoelham. Chefes nunca.", 10, 1, 48);
        DECREE_REST = number(builder, "decreto_espera_minutos", "Quantos minutos até o Decreto Eterno poder segurar outra morte. A espera sobrevive à morte e ao servidor reiniciado.", 10, 1, 1440);
        DECREE_LIFE = real(builder, "decreto_vida", "Com que parte da vida o jogador fica.", 0.5, 0.01, 1);
        DECREE_DAMAGE = real(builder, "decreto_dano", "Dano da explosão de luz, só em inimigos.", 40, 0, 10000);
        DECREE_RADIUS = real(builder, "decreto_raio", "Até quantos blocos ela alcança.", 8, 1, 32);
    }

    private static IntValue number(ModConfigSpec.Builder builder, String name, String about, int normal, int least, int most) {
        return builder.comment(about).defineInRange("metais.armadura." + name, normal, least, most);
    }

    private static DoubleValue real(ModConfigSpec.Builder builder, String name, String about, double normal, double least, double most) {
        return builder.comment(about).defineInRange("metais.armadura." + name, normal, least, most);
    }

    /** Each metal hits half as hard again as the one below. */
    static float scale(RoyalMetal metal) {
        return 1 + 0.5F * metal.ordinal();
    }
}
