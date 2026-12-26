package io.github.felipebfranco.soberania.bridge;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/soberania_bridge-common.toml}. */
public final class BridgeConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CAPITAL = BUILDER
        .comment("Ergue a capital no ponto de nascimento dos mundos novos. Mundos planos nunca a recebem.")
        .define("capital.erguer_em_mundos_novos", true);

    public static final ModConfigSpec.BooleanValue NATIONS = BUILDER
        .comment("Reinos que vivem por conta própria: crescem, negociam, brigam e procuram as colônias dos jogadores.")
        .define("nacoes.ligadas", true);

    public static final ModConfigSpec.BooleanValue NATION_NEWS = BUILDER
        .comment("Conta no chat, uma vez por dia de jogo, o que aconteceu no mundo.")
        .define("nacoes.noticias_no_chat", true);

    public static final ModConfigSpec.BooleanValue ADAPTATION = BUILDER
        .comment("A Adaptabilidade aprende cada tipo de ataque: o mesmo golpe repetido gira a roda e machuca cada vez menos. Desligada, vale só a regra original do mod dela.")
        .define("adaptabilidade.aprende_cada_ataque", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    private BridgeConfig() {}
}
