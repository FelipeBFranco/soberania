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

    public static final ModConfigSpec.BooleanValue MEETINGS = BUILDER
        .comment("De tempos em tempos um companheiro selvagem aparece perto de quem está explorando os biomas dele, também em terreno já conhecido.")
        .define("encontros.ligado", true);

    public static final ModConfigSpec.IntValue MEETING_LEAST = BUILDER
        .comment("Minutos andando pela superfície até o próximo encontro: o menor tempo. Parado, minerando ou voando alto não conta.")
        .defineInRange("encontros.menor_espera", 15, 0, 10000);

    public static final ModConfigSpec.IntValue MEETING_MOST = BUILDER
        .comment("E o maior. O tempo de cada encontro é sorteado entre os dois.")
        .defineInRange("encontros.maior_espera", 30, 0, 10000);

    public static final ModConfigSpec.IntValue MEETING_FIRST = BUILDER
        .comment("Quem ainda não teve nenhum encontro espera no máximo tantos minutos andando pelo primeiro. 0 desliga: o primeiro demora como os outros.")
        .defineInRange("encontros.primeiro", 5, 0, 10000);

    public static final ModConfigSpec.BooleanValue MEETING_WELCOME = BUILDER
        .comment("Quem aparece vem até perto do jogador, e um aviso em cima da barra de itens diz de que lado ele está. Desligado, ele só chama uma vez de longe.")
        .define("encontros.vem_ate_voce", true);

    public static final ModConfigSpec.IntValue MEETING_SMALL = BUILDER
        .comment("Quantas vezes um pequeno (Espeon, Umbreon, Litten) é mais comum que uma montaria, nos biomas que têm os dois.")
        .defineInRange("encontros.pequenos_para_cada_montaria", 2, 1, 100);

    private static final Map<Species, ModConfigSpec.IntValue> ONE_IN = new EnumMap<>(Species.class);

    static {
        for (Species species : Species.wild()) {
            ONE_IN.put(species, BUILDER
                .comment("Os que nascem com o terreno novo: só um em cada tantos chunks dos biomas dele aceita " + species.id() + ". Maior é mais raro; 0 nunca nasce.",
                    "O pack tem perto de 110 de peso em animais por bioma e ele tem 2: com " + species.oneIn() + ", dá um grupo a cada " + 500 * species.oneIn() + " chunks. Quase todos os achados vêm de [encontros].")
                .defineInRange("nascimento.um_em_cada." + species.id(), species.oneIn(), 0, 100000));
        }
    }

    public static final ModConfigSpec.DoubleValue RIDDEN_SPEED = BUILDER
        .comment("Multiplica a velocidade das montarias.")
        .defineInRange("montaria.velocidade", 1.0, 0.1, 3.0);

    private static final Map<Species, ModConfigSpec.DoubleValue> LIFE = new EnumMap<>(Species.class), BITE = new EnumMap<>(Species.class), BLOW = new EnumMap<>(Species.class);

    static {
        for (Species species : Species.values()) {
            LIFE.put(species, BUILDER.comment("Vida depois de domado, em meios corações.")
                .defineInRange("domados." + species.id() + ".vida", species.might().health(), 1.0, 1000000.0));
            BITE.put(species, BUILDER.comment("Dano da mordida, em meios corações.")
                .defineInRange("domados." + species.id() + ".mordida", species.might().bite(), 0.0, 1000000.0));
            BLOW.put(species, BUILDER.comment(species == Species.OKAMI ? "Dano de cada espada solar, em meios corações." : "Dano do golpe próprio, em meios corações.")
                .defineInRange("domados." + species.id() + ".golpe", species.might().blow(), 0.0, 1000000.0));
        }
    }

    public static final ModConfigSpec.DoubleValue MIGHT = BUILDER
        .comment("Um número só para a força dos domados: multiplica a vida e o dano de todos eles.")
        .defineInRange("domados.forca", 1.0, 0.05, 100.0);

    public static final ModConfigSpec.DoubleValue REGENERATION = BUILDER
        .comment("Parte da vida que recuperam por segundo depois de 10 segundos sem luta. 0.02 são 2%.")
        .defineInRange("domados.regeneracao", 0.02, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FAINT = BUILDER
        .comment("Domado, ele não morre: desmaia por tantos segundos e se levanta com 40% da vida. 0 faz com que morra como qualquer animal.",
            "O vazio, o /kill e o próprio dono, agachado, ainda matam.")
        .defineInRange("domados.desmaio", 120, 0, 86400);

    public static final ModConfigSpec.DoubleValue GROWTH_STEP = BUILDER
        .comment("Com o Tensura, quanto a vida e o dano crescem cada vez que o EP dele dobra. 0.1 são 10%. 0 desliga.")
        .defineInRange("domados.crescimento.por_dobro", 0.1, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue GROWTH_MOST = BUILDER
        .comment("O máximo que crescem. 1.0 é o dobro da força de quando foi domado.")
        .defineInRange("domados.crescimento.maximo", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.IntValue BLADES = BUILDER
        .comment("Quantas espadas o Okami domado solta por ataque.")
        .defineInRange("guardiao.espadas", 4, 0, 8);

    public static final ModConfigSpec.IntValue BLADE_COOLDOWN = BUILDER
        .comment("Recarga das espadas, em segundos.")
        .defineInRange("guardiao.recarga_das_espadas", 4, 1, 600);

    public static final ModConfigSpec.DoubleValue SHIELD_POOL = BUILDER
        .comment("Quanto dano o escudo que ele abre no dono segura antes de quebrar, em meios corações. 0 desliga o escudo.")
        .defineInRange("guardiao.escudo.forca", 40.0, 0.0, 10000.0);

    public static final ModConfigSpec.IntValue SHIELD_SECONDS = BUILDER
        .comment("Quanto tempo o escudo dura, em segundos.")
        .defineInRange("guardiao.escudo.duracao", 6, 1, 120);

    public static final ModConfigSpec.IntValue SHIELD_COOLDOWN = BUILDER
        .comment("Recarga do escudo, em segundos, contada a partir de quando ele abre.")
        .defineInRange("guardiao.escudo.recarga", 30, 1, 3600);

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

    public static double life(Species species) {
        return LIFE.get(species).get() * MIGHT.get();
    }

    public static double bite(Species species) {
        return BITE.get(species).get() * MIGHT.get();
    }

    public static double blow(Species species) {
        return BLOW.get(species).get() * MIGHT.get();
    }

    public static int oneIn(Species species) {
        return ONE_IN.get(species).get();
    }
}
