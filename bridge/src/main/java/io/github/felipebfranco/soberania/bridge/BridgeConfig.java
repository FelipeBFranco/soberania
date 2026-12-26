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

    public static final ModConfigSpec.BooleanValue SHADOW_SHIELD = BUILDER
        .comment("Domador das Sombras: metade do dano do portador vai para as sombras dos espaços dele. Desligado, ele sente tudo sozinho.")
        .define("sombras.escudo", true);

    public static final ModConfigSpec.DoubleValue SHADOW_COST = BUILDER
        .comment("Multiplica as magículas gastas para invocar cada sombra. 0 invoca de graça.")
        .defineInRange("sombras.custo", 1.0, 0, 100);

    public static final ModConfigSpec.DoubleValue SHADOW_REST = BUILDER
        .comment("Multiplica o tempo de recarga. A sombra que morre no lugar do portador nunca volta em menos de uma hora.")
        .defineInRange("sombras.recarga", 1.0, 0, 100);

    public static final ModConfigSpec.IntValue SHADOW_TYPES = BUILDER
        .comment("Quantas criaturas diferentes cabem na Legião das Sombras de cada jogador.")
        .defineInRange("sombras.limite_da_colecao", 1024, 10, 4096);

    public static final ModConfigSpec.BooleanValue SHADOW_HUD = BUILDER
        .comment("Só na tela de quem joga: mostra as sombras na lateral.")
        .define("sombras.equipe_na_lateral", true);

    public static final ModConfigSpec.BooleanValue SHADOW_HUD_RIGHT = BUILDER
        .comment("Só na tela de quem joga: põe as sombras do lado direito. Do esquerdo, elas ficam ao lado das habilidades do Tensura.")
        .define("sombras.equipe_na_direita", false);

    static final ModConfigSpec SPEC = BUILDER.build();

    private BridgeConfig() {}
}
