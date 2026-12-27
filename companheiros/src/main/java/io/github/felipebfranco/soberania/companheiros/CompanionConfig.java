package io.github.felipebfranco.soberania.companheiros;

import io.github.felipebfranco.soberania.companheiros.entity.Species;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.EnumMap;
import java.util.Map;

/** {@code config/soberania_companheiros-common.toml}. */
public final class CompanionConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SPAWN = BUILDER
        .comment("Os companheiros nascem sozinhos no mundo. Desligado, só por ovo ou comando.")
        .define("nascimento.ligado", true);

    private static final Map<Species, ModConfigSpec.IntValue> ONE_IN = new EnumMap<>(Species.class);

    static {
        for (Species species : Species.wild()) {
            ONE_IN.put(species, BUILDER
                .comment("Só um em cada tantos chunks dos biomas dele aceita " + species.id() + ". Maior é mais raro; 0 nunca nasce.",
                    "Com " + species.oneIn() + ", dá em média um grupo a cada " + 225 * species.oneIn() + " chunks do bioma quando o terreno é gerado; o dobro aqui, metade dos bichos.")
                .defineInRange("nascimento.um_em_cada." + species.id(), species.oneIn(), 0, 100000));
        }
    }

    public static final ModConfigSpec.DoubleValue RIDDEN_SPEED = BUILDER
        .comment("Multiplica a velocidade das montarias.")
        .defineInRange("montaria.velocidade", 1.0, 0.1, 3.0);

    public static final ModConfigSpec.IntValue BLADES = BUILDER
        .comment("Quantas espadas o guardião solta por ataque.")
        .defineInRange("guardiao.espadas", 4, 0, 8);

    public static final ModConfigSpec.DoubleValue BLADE_DAMAGE = BUILDER
        .comment("Dano de cada espada, em meios corações.")
        .defineInRange("guardiao.dano_da_espada", 5.0, 0.0, 1000.0);

    public static final ModConfigSpec.IntValue BLADE_COOLDOWN = BUILDER
        .comment("Recarga das espadas, em segundos.")
        .defineInRange("guardiao.recarga_das_espadas", 4, 1, 600);

    public static final ModConfigSpec.DoubleValue SHIELD_POOL = BUILDER
        .comment("Quanto dano o escudo segura antes de quebrar, em meios corações. 0 desliga o escudo.")
        .defineInRange("guardiao.forca_do_escudo", 20.0, 0.0, 10000.0);

    public static final ModConfigSpec.IntValue SHIELD_SECONDS = BUILDER
        .comment("Quanto tempo o escudo dura, em segundos.")
        .defineInRange("guardiao.duracao_do_escudo", 6, 1, 120);

    public static final ModConfigSpec.IntValue SHIELD_COOLDOWN = BUILDER
        .comment("Recarga do escudo, em segundos, contada a partir de quando ele abre.")
        .defineInRange("guardiao.recarga_do_escudo", 30, 1, 3600);

    public static final ModConfigSpec.DoubleValue DIFFICULTY = BUILDER
        .comment("O número da luta contra o Okami do templo. 1.0 é difícil de verdade; 0.7 é mais leve, 1.3 é cruel.",
            "Multiplica a vida dele e o dano de todo golpe, e encurta as pausas e os avisos (nunca abaixo de 0,6 segundo).")
        .defineInRange("okami.dificuldade", 1.0, 0.25, 3.0);

    public static final ModConfigSpec.DoubleValue BOSS_LIFE = BUILDER
        .comment("Vida dele contra um jogador, em meios corações. O dragão do End tem 200.")
        .defineInRange("okami.vida", 3300.0, 1.0, 1000000.0);

    public static final ModConfigSpec.DoubleValue BOSS_LIFE_PER_PLAYER = BUILDER
        .comment("Quanto da vida (e do escudo) cada jogador a mais na arena acrescenta: 0.9 são 90%.")
        .defineInRange("okami.vida_por_jogador_a_mais", 0.9, 0.0, 10.0);

    public static final ModConfigSpec.IntValue BOSS_MOST_PLAYERS = BUILDER
        .comment("A partir de quantos jogadores a vida e o teto por segundo param de crescer.")
        .defineInRange("okami.jogadores_contados", 5, 1, 100);

    public static final ModConfigSpec.DoubleValue BOSS_CAP_HIT = BUILDER
        .comment("O máximo de vida que um golpe tira dele, em meios corações, por mais forte que seja.")
        .defineInRange("okami.teto_por_golpe", 24.0, 1.0, 1000000.0);

    public static final ModConfigSpec.DoubleValue BOSS_CAP_SECOND = BUILDER
        .comment("O máximo de vida por segundo que cada jogador tira dele, somando os golpes dele, dos bichos e das sombras dele.",
            "Quem fica sem alcançá-lo guarda até 3 segundos disso para quando voltar.")
        .defineInRange("okami.teto_por_segundo", 12.0, 1.0, 1000000.0);

    public static final ModConfigSpec.DoubleValue BOSS_SHIELD = BUILDER
        .comment("Quanto dano quebra o escudo da terceira e da quarta fases, contra um jogador. 0 desliga o escudo.")
        .defineInRange("okami.escudo.forca", 110.0, 0.0, 1000000.0);

    public static final ModConfigSpec.IntValue BOSS_SHIELD_SECONDS = BUILDER
        .comment("Segundos para quebrar o escudo. Passou disso, ele explode e o Okami se cura.")
        .defineInRange("okami.escudo.segundos", 14, 4, 120);

    public static final ModConfigSpec.IntValue BOSS_SHIELD_EVERY = BUILDER
        .comment("De quantos em quantos segundos ele abre o escudo.")
        .defineInRange("okami.escudo.intervalo", 40, 15, 3600);

    public static final ModConfigSpec.DoubleValue BOSS_SHIELD_HEAL = BUILDER
        .comment("Parte da vida que ele recupera com um escudo que ninguém quebrou. É a única cura dele.")
        .defineInRange("okami.escudo.cura", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.IntValue BOSS_SUN_EVERY = BUILDER
        .comment("Na última fase, segundos entre o primeiro sol e o segundo. Cada sol encurta o próximo em 4 segundos.")
        .defineInRange("okami.sol.intervalo", 28, 8, 3600);

    public static final ModConfigSpec.IntValue BOSS_SUN_LEAST = BUILDER
        .comment("O menor intervalo a que os sóis chegam.")
        .defineInRange("okami.sol.menor_intervalo", 16, 8, 3600);

    public static final ModConfigSpec.DoubleValue BOSS_HEAT_AFTER = BUILDER
        .comment("Minutos de luta até a arena começar a esquentar. 0 desliga o calor.")
        .defineInRange("okami.calor.depois_de", 10.0, 0.0, 1000.0);

    public static final ModConfigSpec.DoubleValue BOSS_HEAT = BUILDER
        .comment("Parte da vida máxima que o calor tira de todos a cada 2 segundos; a cada minuto soma outra igual. 0.02 são 2%.")
        .defineInRange("okami.calor.dano_minimo", 0.02, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BOSS_MOST_BLOW = BUILDER
        .comment("O máximo que um golpe só tira de um jogador, como parte da vida máxima dele. Abaixo de 1, nada mata sozinho quem está de vida cheia.")
        .defineInRange("okami.maior_golpe", 0.6, 0.05, 1.0);

    public static final ModConfigSpec.IntValue BOSS_COOLDOWN = BUILDER
        .comment("Minutos, depois de uma vitória, até o altar aceitar outra luta.")
        .defineInRange("okami.descanso", 30, 0, 100000);

    public static final ModConfigSpec.IntValue XP_FIRST = BUILDER
        .comment("Pontos de experiência para cada participante na primeira vitória dele. O primeiro dragão do End dá 12000.")
        .defineInRange("okami.experiencia.primeira_vitoria", 24000, 0, 10000000);

    public static final ModConfigSpec.IntValue XP_AGAIN = BUILDER
        .comment("Pontos de experiência para cada participante nas vitórias seguintes. O dragão dá 500.")
        .defineInRange("okami.experiencia.outras_vitorias", 1000, 0, 10000000);

    public static final ModConfigSpec.IntValue ARENA_RADIUS = BUILDER
        .comment("Raio da arena em volta do altar, em blocos. O chefe não sai dela e só conta quem está dentro.")
        .defineInRange("okami.arena.raio", 24, 8, 64);

    public static final ModConfigSpec.IntValue ARENA_HEIGHT = BUILDER
        .comment("Altura da arena acima do altar, em blocos.")
        .defineInRange("okami.arena.altura", 24, 6, 128);

    public static final ModConfigSpec.BooleanValue ARENA_SEALED = BUILDER
        .comment("Durante a luta, ninguém põe nem quebra blocos na arena, nem com explosão.")
        .define("okami.arena.intocavel", true);

    /** What hurts in the fight: the common damage, in half hearts, and the share of the victim's life. */
    public enum Blow {
        BITE("mordida", 10, 0.12), CHARGE("investida", 16, 0.22), SWEEP("varrida", 14, 0.18), SWORD("espada", 9, 0.12), WAVE("onda", 11, 0.15),
        BURST("estouro", 16, 0.35), SUN("sol", 22, 0.45), HEAT("calor", 0, 0);

        /** Also the name of its kind of damage: each blow is one of its own, so that it is learned and resisted on its own. */
        public final String id;
        private final double damage, share;

        Blow(String id, double damage, double share) {
            this.id = id;
            this.damage = damage;
            this.share = share;
        }
    }

    private static final Map<Blow, ModConfigSpec.DoubleValue> BLOWS = new EnumMap<>(Blow.class), SHARES = new EnumMap<>(Blow.class);

    static {
        for (Blow blow : Blow.values()) {
            if (blow == Blow.HEAT) continue;
            BLOWS.put(blow, BUILDER
                .comment("Dano comum, em meios corações, que a armadura diminui. No difícil é uma vez e meia; no fácil, perto da metade.")
                .defineInRange("okami.dano." + blow.id, blow.damage, 0.0, 1000000.0));
            SHARES.put(blow, BUILDER
                .comment("Parte da vida máxima do alvo que o golpe tira além do dano comum. Armadura, encantamento e resistência não a diminuem.")
                .defineInRange("okami.dano_minimo." + blow.id, blow.share, 0.0, 1.0));
        }
    }

    static final ModConfigSpec SPEC = BUILDER.build();

    private CompanionConfig() {}

    public static double difficulty() {
        return DIFFICULTY.get();
    }

    /** With the difficulty. */
    public static double damage(Blow blow) {
        return blow == Blow.HEAT ? 0 : BLOWS.get(blow).get() * difficulty();
    }

    /** With the difficulty. The heat has its own count. */
    public static double share(Blow blow) {
        return blow == Blow.HEAT ? 0 : SHARES.get(blow).get() * difficulty();
    }

    public static int oneIn(Species species) {
        return ONE_IN.get(species).get();
    }
}
