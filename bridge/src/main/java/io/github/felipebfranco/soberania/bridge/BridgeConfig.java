package io.github.felipebfranco.soberania.bridge;

import io.github.felipebfranco.soberania.bridge.tiers.ToolSettings;
import io.github.felipebfranco.soberania.bridge.tiers.ArmorConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/soberania_bridge-common.toml}. */
public final class BridgeConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CAPITAL = BUILDER
        .comment("Ergue a capital no ponto de nascimento dos mundos novos. Mundos planos nunca a recebem.")
        .define("capital.erguer_em_mundos_novos", true);

    public static final ModConfigSpec.BooleanValue BARRIER = BUILDER
        .comment("Barreira em volta da capital: criatura maligna que encosta nela é vaporizada, sem deixar nada. As listas são as tags de criatura soberania_bridge:barreira_vaporiza e soberania_bridge:barreira_ignora.")
        .define("barreira.ligada", true);

    public static final ModConfigSpec.IntValue BARRIER_GAP = BUILDER
        .comment("Quantos blocos para fora da muralha a barreira fica.")
        .defineInRange("barreira.folga", 8, 0, 64);

    public static final ModConfigSpec.BooleanValue BARRIER_EFFECTS = BUILDER
        .comment("O clarão roxo de quem encosta e o brilho leve da barreira de perto. Desligado no servidor, a criatura some na hora; desligado só no computador de quem joga, ele não vê os efeitos.")
        .define("barreira.efeitos", true);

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
        .comment("Só na tela de quem joga: mostra as sombras na borda direita da tela. Quando nada acontece, ela se recolhe.")
        .define("sombras.equipe_na_lateral", true);

    public static final ModConfigSpec.BooleanValue GUARDS_SPEAK = BUILDER
        .comment("De vez em quando um guarda imperial solta uma frase, acima da cabeça, só para quem está perto. Desligado, eles só falam quando alguém fala com eles.")
        .define("guardas.falam_sozinhos", true);

    public static final ModConfigSpec.IntValue GUARDS_PAUSE = BUILDER
        .comment("Quantos segundos, em média, entre uma frase e outra. Fala um guarda por vez no servidor inteiro.")
        .defineInRange("guardas.pausa_em_segundos", 120, 20, 3600);

    public static final ModConfigSpec.IntValue STIFLERITA_RARITY = BUILDER
        .comment("Metais do reino: um em cada quantos chunks tem veio de Stiflerita, no fundo do mundo. 0 não põe nenhum. Vale para os chunks que ainda não receberam os seus.")
        .defineInRange("metais.stiflerita_a_cada_chunks", 2, 0, 1000);

    public static final ModConfigSpec.IntValue VELARITA_RARITY = BUILDER
        .comment("O mesmo para a Velarita, no Nether.")
        .defineInRange("metais.velarita_a_cada_chunks", 3, 0, 1000);

    public static final ModConfigSpec.IntValue SOBERANIO_RARITY = BUILDER
        .comment("O mesmo para o Soberânio, nas ilhas de fora do End.")
        .defineInRange("metais.soberanio_a_cada_chunks", 3, 0, 1000);

    public static final ModConfigSpec.IntValue VEINS_PER_TICK = BUILDER
        .comment("Quantos chunks por tique recebem os veios. Os outros esperam a vez.")
        .defineInRange("metais.chunks_por_tique", 4, 1, 64);

    public static final ModConfigSpec.BooleanValue METAL_MOTION = BUILDER
        .comment("Só na tela de quem joga: as armas e as armaduras dos metais do reino se mexem e a luz delas pulsa. Desligado, ficam paradas, com a luz acesa.")
        .define("metais.animacoes", true);

    public static final ToolSettings TOOLS = new ToolSettings(BUILDER);

    public static final ModConfigSpec.BooleanValue METAL_GAUGE = BUILDER
        .comment("Só na tela de quem joga: o medidor pequeno, embaixo da mira, que mostra quanto falta para o estado especial da armadura.")
        .define("metais.medidor", true);

    static {
        ArmorConfig.define(BUILDER);
    }

    static final ModConfigSpec SPEC = BUILDER.build();

    private BridgeConfig() {}
}
