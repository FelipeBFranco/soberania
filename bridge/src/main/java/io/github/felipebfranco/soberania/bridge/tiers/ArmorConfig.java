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
