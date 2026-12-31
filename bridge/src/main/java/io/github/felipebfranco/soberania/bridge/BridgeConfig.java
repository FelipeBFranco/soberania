package io.github.felipebfranco.soberania.bridge;

import io.github.felipebfranco.soberania.bridge.tiers.ToolSettings;
import io.github.felipebfranco.soberania.bridge.tiers.ArmorConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** {@code config/soberania_bridge-common.toml}. */
public final class BridgeConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CAPITAL = BUILDER
        .comment("Ergue a capital no ponto de nascimento dos mundos novos. Mundos planos nunca a recebem.")
        .define("capital.erguer_em_mundos_novos", true);

    public static final ModConfigSpec.BooleanValue DOOR_PAIRS = BUILDER
        .comment("Duas portas lado a lado, com as dobradiças nas pontas, abrem e fecham juntas com um clique. Vale no mundo inteiro.")
        .define("portas.abrem_em_par", true);

    public static final ModConfigSpec.BooleanValue SIGNS = BUILDER
        .comment("Só na tela de quem joga: os letreiros que flutuam na capital e dizem o que fica em cada lugar.")
        .define("letreiros.ligados", true);

    public static final ModConfigSpec.DoubleValue SIGNS_REACH = BUILDER
        .comment("Só na tela de quem joga: multiplica a distância de onde os letreiros aparecem.")
        .defineInRange("letreiros.distancia", 1.0, 0.25, 3);

    public static final ModConfigSpec.DoubleValue SIGNS_SIZE = BUILDER
        .comment("Só na tela de quem joga: multiplica o tamanho dos letreiros.")
        .defineInRange("letreiros.tamanho", 1.0, 0.5, 2);

    public static final ModConfigSpec.BooleanValue SIGNS_IN_PHOTOS = BUILDER
        .comment("Só na tela de quem joga: os letreiros continuam na tela quando a interface é escondida com F1, para saírem na foto.")
        .define("letreiros.aparecem_com_f1", false);

    public static final ModConfigSpec.BooleanValue BARRIER = BUILDER
        .comment("Barreira em volta da capital: criatura maligna que encosta nela é vaporizada, sem deixar nada. As listas são as tags de criatura soberania_bridge:barreira_vaporiza e soberania_bridge:barreira_ignora.")
        .define("barreira.ligada", true);

    public static final ModConfigSpec.IntValue BARRIER_GAP = BUILDER
        .comment("Quantos blocos para fora da muralha a barreira fica.")
        .defineInRange("barreira.folga", 8, 0, 64);

    public static final ModConfigSpec.BooleanValue BARRIER_EFFECTS = BUILDER
        .comment("O clarão roxo de quem encosta e o brilho leve da barreira de perto. Desligado no servidor, a criatura some na hora; desligado só no computador de quem joga, ele não vê os efeitos.")
        .define("barreira.efeitos", true);

    public static final ModConfigSpec.BooleanValue PASSAGE = BUILDER
        .comment("O comando /soberania imperio: um círculo mágico leva quem chamou, de qualquer mundo, para o meio da praça da capital.")
        .define("imperio.teleporte", true);

    public static final ModConfigSpec.IntValue PASSAGE_SECONDS = BUILDER
        .comment("Quantos segundos o círculo leva para completar a passagem. Tomar dano antes disso cancela.")
        .defineInRange("imperio.segundos", 10, 3, 120);

    public static final ModConfigSpec.BooleanValue NATIONS = BUILDER
        .comment("Reinos que vivem por conta própria: crescem, negociam, brigam e procuram as colônias dos jogadores.")
        .define("nacoes.ligadas", true);

    public static final ModConfigSpec.BooleanValue NATION_NEWS = BUILDER
        .comment("Conta no chat, uma vez por dia de jogo, o que aconteceu no mundo.")
        .define("nacoes.noticias_no_chat", true);

    public static final ModConfigSpec.IntValue SHOP_PURSE = BUILDER
        .comment("Quanto os compradores da capital pagam por dia a cada jogador, em porcentagem da bolsa de cada um. Com 100, os cinco juntos pagam até 940 bronzes. 50 é a metade, 200 o dobro, 0 ninguém compra.")
        .defineInRange("lojas.bolsa_por_cento", 100, 0, 10000);

    public static final ModConfigSpec.BooleanValue ADAPTATION = BUILDER
        .comment("A Adaptabilidade aprende cada tipo de ataque: o mesmo golpe repetido gira a roda e machuca cada vez menos. Desligada, vale só a regra original do mod dela.")
        .define("adaptabilidade.aprende_cada_ataque", true);

    public static final ModConfigSpec.IntValue ADAPTATION_GREAT_TURNS = BUILDER
        .comment("Quantos giros a roda leva para aprender cada golpe de um chefe ou de outro jogador. Das outras criaturas são sempre 4.")
        .defineInRange("adaptabilidade.giros_contra_chefe", 8, 4, 100);

    public static final ModConfigSpec.IntValue ADAPTATION_GREAT_MOST = BUILDER
        .comment("Quanto do golpe de um chefe ou de outro jogador a adaptação completa tira, em porcentagem. Com 100, ela volta a dar imunidade.")
        .defineInRange("adaptabilidade.reducao_contra_chefe", 75, 0, 100);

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

    public static final ModConfigSpec.BooleanValue SHADOW_FRIENDS_PASS = BUILDER
        .comment("O portador e as sombras dele se atravessam sempre. Ligado, os amigos dele (time do FTB, time aliado e grupo da guilda) também atravessam as sombras.")
        .define("sombras.amigos_atravessam", true);

    public static final ModConfigSpec.IntValue SHADOW_GUARD_RANGE = BUILDER
        .comment("Até quantos blocos do portador as sombras defendem quem é do grupo dele (mesmo time do FTB ou mesmo grupo da guilda): elas atacam quem ferir o amigo.",
            "O portador vem sempre primeiro. As sombras só partem para inimigo a até 40 blocos delas. 0 desliga, e elas voltam a defender só o portador.")
        .defineInRange("sombras.defende_o_grupo_ate", 32, 0, 40);

    public static final ModConfigSpec.BooleanValue GROUP_PEACE = BUILDER
        .comment("Quem é do mesmo grupo (mesmo time do FTB ou mesmo grupo da guilda) não se fere nem se empurra com golpe direto, com qualquer arma ou de mão vazia. Flecha e magia não entram nisso.")
        .define("grupo.golpe_direto_nao_fere", true);

    /** Of the screen. */
    public enum Side { ESQUERDA, DIREITA }

    public static final ModConfigSpec.BooleanValue MISSION_HUD = BUILDER
        .comment("Só na tela de quem joga: mostra as missões aceitas, quanto falta e com quem falar. Há uma tecla sem uso marcado para ligar e desligar, em Controles.")
        .define("missoes.painel", true);

    public static final ModConfigSpec.EnumValue<Side> MISSION_SIDE = BUILDER
        .comment("Só na tela de quem joga: de que lado fica o painel das missões.")
        .defineEnum("missoes.painel_lado", Side.ESQUERDA);

    public static final ModConfigSpec.IntValue MISSION_DOWN = BUILDER
        .comment("Só na tela de quem joga: desce o painel das missões, se outra coisa estiver no lugar dele.")
        .defineInRange("missoes.painel_descer", 0, 0, 400);

    public static final ModConfigSpec.BooleanValue MISSION_GUILD = BUILDER
        .comment("O painel mostra também os contratos do quadro da guilda e as encomendas dos anões.")
        .define("missoes.painel_com_guilda", true);

    public static final ModConfigSpec.BooleanValue LEARN_FOR_FREE = BUILDER
        .comment("Aprender habilidade não gasta magícula, aura nem energia da alma, nem a atual nem a máxima. Os requisitos e o custo de usar continuam.",
            "Para voltar atrás: desligue aqui e rode /gamerule mpSkillCost 100 e /gamerule uniqueSECost true, que ficam salvos no mundo.")
        .define("habilidades.aprender_sem_gastar", true);

    public static final ModConfigSpec.BooleanValue GUARDS_SPEAK = BUILDER
        .comment("De vez em quando um guarda imperial solta uma frase, acima da cabeça, só para quem está perto. Desligado, eles só falam quando alguém fala com eles.")
        .define("guardas.falam_sozinhos", true);

    public static final ModConfigSpec.IntValue GUARDS_PAUSE = BUILDER
        .comment("Quantos segundos, em média, entre uma frase e outra. Fala um guarda por vez no servidor inteiro.")
        .defineInRange("guardas.pausa_em_segundos", 120, 20, 3600);

    public static final ModConfigSpec.DoubleValue DUNGEON_HARD = BUILDER
        .comment("Vida a mais das criaturas que saem dos geradores nas masmorras difíceis: 0.75 é 75% a mais, e o dano cresce a metade disso. A lista é a tag de estrutura soberania:masmorras/dificeis. 0 desliga.")
        .defineInRange("masmorras.dificeis", 0.75, 0, 20);

    public static final ModConfigSpec.DoubleValue DUNGEON_COLOSSAL = BUILDER
        .comment("O mesmo para as masmorras colossais, da tag soberania:masmorras/colossais.")
        .defineInRange("masmorras.colossais", 1.5, 0, 20);

    public static final ModConfigSpec.BooleanValue CASTLE_MAP = BUILDER
        .comment("Cartógrafo vende o mapa do Castelo Perdido. A busca do castelo trava o servidor por um instante cada vez que a oferta nasce.")
        .define("masmorras.mapa_do_castelo", false);
    public static final ModConfigSpec.BooleanValue ABSORB = BUILDER
        .comment("A Adaptabilidade absorve para sempre parte da vida, do EP, da magícula e dos outros atributos de quem o portador mata, conforme a criatura; e 75% das habilidades, ou todas com ela dominada. Desligada, o que já foi absorvido para de valer, mas continua guardado.")
        .define("adaptabilidade.absorve_ao_matar", true);

    public static final ModConfigSpec.BooleanValue ABSORB_ONCE = BUILDER
        .comment("Cada espécie dá os atributos uma vez só, como na Gula do Tensura. Desligado, cada morte dá de novo, sem fim.")
        .define("adaptabilidade.uma_vez_por_especie", true);

    public static final ModConfigSpec.IntValue ABSORB_COMMON = BUILDER
        .comment("Parte dos atributos que uma criatura comum entrega, em porcentagem. Dominada, a habilidade leva dois terços a mais (75 vira 125).")
        .defineInRange("adaptabilidade.parte_comum", 10, 0, 1000);
    public static final ModConfigSpec.IntValue ABSORB_STRONG = BUILDER
        .comment("O mesmo, para criatura forte que não é chefe.")
        .defineInRange("adaptabilidade.parte_forte", 40, 0, 1000);
    public static final ModConfigSpec.IntValue ABSORB_BOSS = BUILDER
        .comment("O mesmo, para chefe.")
        .defineInRange("adaptabilidade.parte_chefe", 75, 0, 1000);
    public static final ModConfigSpec.IntValue ABSORB_STRONG_EP = BUILDER
        .comment("A partir de quanto EP uma criatura conta como forte.")
        .defineInRange("adaptabilidade.forte_a_partir_de_ep", 20000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue ABSORB_STRONG_LIFE = BUILDER
        .comment("Ou a partir de quanta vida, como o Warden, que tem pouco EP.")
        .defineInRange("adaptabilidade.forte_a_partir_de_vida", 200, 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> ABSORB_ROOMS = BUILDER
        .comment("Quanto do absorvido o corpo aguenta, conforme o EP do próprio jogador, sem contar o absorvido. O que passa fica guardado e se solta quando ele evolui.",
            "Cada linha: EP, vida, ataque, armadura, tenacidade da armadura, vida espiritual. Dominada, a habilidade aguenta um quarto a mais. Vazio, não há teto.")
        .defineListAllowEmpty("adaptabilidade.teto_por_evolucao", List.of(
            "0 60 6 5 2 300", "100000 150 15 10 5 750", "400000 500 30 20 10 2500", "2000000 1000 50 30 15 5000"), () -> "", line -> line instanceof String);

    public static final ModConfigSpec.DoubleValue ABSORB_ENERGY_ROOM = BUILDER
        .comment("Magícula e aura absorvidas contam até quantas vezes a magícula e a aura do próprio jogador. O resto fica guardado. 0 não tem teto.")
        .defineInRange("adaptabilidade.teto_de_energia", 1.0, 0, 1_000_000);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> ABSORB_BROKEN = BUILDER
        .comment("Multiplicadores e barreiras que quebram o jogo se somados: nunca são absorvidos, e quem já os tinha absorvido deixa de tê-los. Tirar um daqui faz ele voltar a valer.")
        .defineListAllowEmpty("adaptabilidade.atributos_quebrados", List.of(
            "tensura:chant_speed", "tensura:multilayer_barrier", "tensura:magic_barrier", "tensura:physical_barrier", "tensura:barrier_boost",
            "tensura:dodge_negate_chance", "tensura:projectile_dodge_chance", "tensura:melee_dodge_chance", "tensura:dodge_strength", "tensura:dodge_invulnerability",
            "tensura:aura_regeneration_multiplier", "tensura:magicule_regeneration_multiplier", "tensura:spiritual_health_regeneration",
            "tensura:aura_gain", "tensura:magicule_gain", "tensura:ability_learning_gain", "tensura:ability_mastery_gain",
            "tensura:darkness_boost", "tensura:earth_boost", "tensura:flame_boost", "tensura:gravity_boost", "tensura:illusion_boost", "tensura:light_boost",
            "tensura:lightning_boost", "tensura:sound_boost", "tensura:space_boost", "tensura:water_boost", "tensura:wind_boost",
            "tensura:darkness_resistance", "tensura:earth_resistance", "tensura:flame_resistance", "tensura:light_resistance", "tensura:space_resistance",
            "tensura:water_resistance", "tensura:wind_resistance", "tensura:magic_resistance", "tensura:resistance_degradation", "tensura:law_degradation",
            "tensura:darkness_resist_degradation", "tensura:earth_resist_degradation", "tensura:flame_resist_degradation", "tensura:gravity_resist_degradation",
            "tensura:light_resist_degradation", "tensura:lightning_resist_degradation", "tensura:physical_resist_degradation", "tensura:space_resist_degradation",
            "tensura:water_resist_degradation", "tensura:wind_resist_degradation", "tensura:magic_cost_multiplier", "tensura:magic_interference", "tensura:barrier_cost",
            "manascore_attribute:critical_attack_chance", "manascore_attribute:critical_damage_multiplier",
            "minecraft:generic.knockback_resistance", "minecraft:generic.explosion_knockback_resistance"),
            () -> "", line -> line instanceof String);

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
    public static final ModConfigSpec.ConfigValue<List<? extends String>> FATE_BARRED = BUILDER
        .comment("Grimório do Destino: habilidades únicas que ele nunca sorteia. Tire uma daqui e ela volta ao sorteio.")
        .defineListAllowEmpty("destino.fora_do_sorteio", List.of("soberania:domador_das_sombras", "tensuramoreskills:adaptability"), () -> "", id -> id instanceof String);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> FATE_EXTRAS = BUILDER
        .comment("Habilidades a mais no sorteio, além da lista startingSkills de config/tensura/reincarnation_config.toml, que é a mesma da reencarnação.")
        .defineListAllowEmpty("destino.a_mais_no_sorteio", List.of(), () -> "", id -> id instanceof String);

    public static final ModConfigSpec.BooleanValue FATE_CHARGES = BUILDER
        .comment("Grimório do Destino cobra a Energia da Alma do Mysticism, como aprender uma única do jeito normal. Se faltar energia, o livro não é gasto e diz quanto falta.")
        .define("destino.cobra_energia_da_alma", false);

    public static final ModConfigSpec.BooleanValue FATE_NEWS = BUILDER
        .comment("Conta no chat, para todos, qual habilidade o Grimório do Destino deu. Desligado, só quem abriu fica sabendo.")
        .define("destino.anuncia_no_chat", true);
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
