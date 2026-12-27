package io.github.felipebfranco.soberania.bridge;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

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

    public static final ModConfigSpec.BooleanValue ABSORB = BUILDER
        .comment("A Adaptabilidade absorve para sempre parte da vida, do EP, da magícula e dos outros atributos de quem o portador mata: 75%, e 125% com ela dominada; e 75% ou 100% das habilidades. Desligada, o que já foi absorvido para de valer, mas continua guardado.")
        .define("adaptabilidade.absorve_ao_matar", true);

    public static final ModConfigSpec.BooleanValue ABSORB_ONCE = BUILDER
        .comment("Cada espécie dá os atributos uma vez só, como na Gula do Tensura. Desligado, cada morte dá de novo, sem fim.")
        .define("adaptabilidade.uma_vez_por_especie", true);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> ABSORB_NOT = BUILDER
        .comment("Atributos que nunca são absorvidos: ou mudam o corpo e o alcance do portador, ou o número da criatura não quer dizer o mesmo num jogador. Tirar um daqui faz ele ser absorvido das próximas mortes.")
        .defineListAllowEmpty("adaptabilidade.atributos_de_fora", List.of(
            "minecraft:generic.scale", "minecraft:generic.gravity", "minecraft:generic.follow_range", "minecraft:generic.movement_speed",
            "minecraft:generic.flying_speed", "minecraft:generic.step_height", "minecraft:generic.jump_strength", "minecraft:generic.attack_speed",
            "minecraft:generic.fall_damage_multiplier", "minecraft:generic.safe_fall_distance", "minecraft:generic.burning_time",
            "minecraft:player.entity_interaction_range", "minecraft:player.block_interaction_range", "minecraft:generic.attack_knockback", "minecraft:zombie.spawn_reinforcements",
            "neoforge:nametag_distance", "neoforge:swim_speed", "manascore_attribute:swim_speed_multiplier", "minecolonies:mc_mob_damage",
            "tensura:presence_sense", "tensura:presence_sense_radius",
            "tensura:height_multiplier", "tensura:width_multiplier", "tensura:limited_spiritual_max_aura", "tensura:limited_spiritual_max_magicule"),
            () -> "", line -> line instanceof String);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> ABSORB_LIMITS = BUILDER
        .comment("Teto do total absorvido de cada atributo. Vazio, não há teto. Exemplo: [\"minecraft:generic.max_health=2000\", \"minecraft:generic.attack_damage=200\"]")
        .defineListAllowEmpty("adaptabilidade.tetos", List.of(), () -> "", line -> line instanceof String);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> PLACES_OFF = BUILDER
        .comment("Ambientes a que a Adaptabilidade não se adapta: agua, fogo, minecraft:freeze, minecraft:drown, preso, escuro, vazio.")
        .defineListAllowEmpty("adaptabilidade.ambientes_desligados", List.of(), () -> "", line -> line instanceof String);

    public static final ModConfigSpec.IntValue VOID_FLIGHT = BUILDER
        .comment("Por quantos segundos quem se adaptou ao vazio voa para sair dele. O tempo volta quando pisa em chão firme.")
        .defineInRange("adaptabilidade.voo_no_vazio_segundos", 30, 0, 600);

    static final ModConfigSpec SPEC = BUILDER.build();

    private BridgeConfig() {}
}
