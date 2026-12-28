package io.github.felipebfranco.soberania.companheiros.fight;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

/** Plain program, run by the "regras" task of the build: there is no test library to download. */
public final class SunRulesTest {
    private static int checks;

    public static void main(String[] args) {
        life();
        phases();
        gate();
        moves();
        warnings();
        shares();
        ending();
        fights();
        spawns();
        orbs();
        pets();
        System.out.println(checks + " contas conferidas");
    }

    private static void life() {
        same(3300, SunRules.life(3300, 0.9, 1, 5), "um jogador");
        same(6270, SunRules.life(3300, 0.9, 2, 5), "dois jogadores");
        same(3300, SunRules.life(3300, 0.9, 0, 5), "ninguém não diminui");
        same(SunRules.life(3300, 0.9, 5, 5), SunRules.life(3300, 0.9, 9, 5), "o limite de jogadores vale");
    }

    private static void phases() {
        int[] want = {1, 1, 2, 2, 3, 3, 4, 4};
        float[] at = {1, 0.76F, 0.75F, 0.51F, 0.5F, 0.26F, 0.25F, 0.01F};
        for (int i = 0; i < at.length; i++) same(want[i], SunRules.phaseAt(at[i]), "fase em " + at[i]);
        for (int phase = 1; phase < SunRules.PHASES; phase++) same(SunRules.floor(phase), SunRules.ceiling(phase + 1), "uma fase começa onde a outra acaba");
        same(0, SunRules.floor(SunRules.PHASES), "a última acaba sem vida");
    }

    private static void gate() {
        DamageGate gate = new DamageGate();
        same(24, blow(gate, 1_000_000, 100, 24, 10), "teto por golpe");
        same(6, blow(gate, 1_000_000, 100, 24, 10), "acaba o que tinha guardado");
        same(0, blow(gate, 5, 100, 24, 10), "acabou");
        same(5, blow(gate, 20, 110, 24, 10), "meio segundo devolve metade de um segundo");
        same(3, blow(gate, 3, 1000, 24, 10), "golpe fraco passa inteiro");
        same(0, blow(gate, -4, 1000, 24, 10), "dano negativo não cura");
        ok(blow(new DamageGate(), Float.POSITIVE_INFINITY, 0, 24, 10) == 24, "dano infinito para no teto");
        same(7, DamageGate.allow(100, 24, 30, 7), "vale o menor dos dois tetos, o do jogador e o de todos");
        // Two who strike every tick, with the limits of the config: each blow is allowed less than 1, and the last phase still ends.
        DamageGate all = new DamageGate(), one = new DamageGate(), other = new DamageGate();
        float life = 1000, end = SunRules.end(SunRules.PHASES, life);
        int tick = 0;
        for (boolean over = false; !over; tick++) {
            ok(tick < 2000, "a última fase acaba com golpes a cada tique, parou em " + life);
            for (DamageGate own : new DamageGate[] {one, other}) {
                float taken = DamageGate.allow(5000, 24, all.room(tick, 32), own.room(tick, 16));
                all.take(taken);
                own.take(taken);
                over |= taken > 0 && life - taken <= end;
                life = Math.max(end, life - taken);
            }
        }
        same(1, end, "a última fase acaba com 1 de vida");
    }

    private static float blow(DamageGate gate, float damage, long tick, double perHit, double perSecond) {
        float taken = DamageGate.allow(damage, perHit, gate.room(tick, perSecond));
        gate.take(taken);
        return taken;
    }

    private static void moves() {
        Random random = new Random(7);
        for (int phase = 1; phase <= SunRules.PHASES; phase++) {
            Set<SunMove> seen = EnumSet.noneOf(SunMove.class);
            SunMove last = SunMove.NONE;
            for (int i = 0; i < 2000; i++) {
                SunMove move = SunMove.draw(phase, last, random.nextDouble());
                ok(move != last && move.weight > 0 && move.firstPhase <= phase, "golpe da fase, sem repetir");
                seen.add(last = move);
            }
            same(phase == 1 ? 2 : 4, seen.size(), "golpes sorteados na fase " + phase);
            SunMove.draw(phase, last, 1);
        }
        for (int phase = 1; phase < SunRules.PHASES; phase++) ok(SunRules.rest(phase, 1, false) > SunRules.rest(phase + 1, 1, false), "cada fase descansa menos");
        for (int phase = 1; phase <= SunRules.PHASES; phase++) ok(SunRules.rest(phase, 1, true) <= 6, "com a arena em brasa ele quase não descansa");
    }

    /** Blocks that somebody who runs covers in a tick, and the ticks they take to see the warning. */
    private static final double RUN = 0.28;
    private static final int SEE = 5;

    /** Whoever stands at the worst place still gets out in time, in every phase, at difficulty 1. */
    private static void warnings() {
        System.out.println("avisos em segundos, por fase:");
        for (SunMove move : new SunMove[] {SunMove.BITE, SunMove.CHARGE, SunMove.SWEEP, SunMove.WAVE, SunMove.SUN}) {
            double out = switch (move) {
                case BITE -> 2.6 + 0.3;
                case CHARGE -> 1.2 + 0.4 + 0.3;
                case SWEEP -> 6.5 + 0.3 - 2.2;
                case WAVE -> 3.5 + 0.3 - 2.2;
                default -> SunRules.SHELTER_REACH;
            };
            StringBuilder line = new StringBuilder("  ").append(move);
            for (int phase = move.firstPhase; phase <= SunRules.PHASES; phase++) {
                int ticks = move.warning(phase, 1);
                line.append(String.format(" %.2f", ticks / 20.0));
                ok(ticks >= SunRules.LEAST_WARNING && (ticks - SEE) * RUN >= out, move + " na fase " + phase + ": dá para sair");
                ok(phase == 1 || ticks <= move.warning(phase - 1, 1), "o aviso só encurta");
                for (double hard : new double[] {0.25, 0.7, 1.3, 2, 3}) ok(move.warning(phase, hard) >= SunRules.LEAST_WARNING, "0,6 s em qualquer dificuldade");
            }
            System.out.println(line);
        }
        for (int phase = 1; phase <= SunRules.PHASES; phase++) {
            int ticks = SunRules.warning(SunRules.SWORD, SunRules.SWORD_LEAST, phase, 1);
            ok((ticks - SEE) * RUN >= 2.2 + 0.3, "espada na fase " + phase + ": dá para sair");
            System.out.printf("  espada na fase %d: %.2f%n", phase, ticks / 20.0);
        }
        ok((SunRules.BURST - SEE) * RUN >= 10 + 0.3 - 2.2, "do estouro do escudo dá para fugir");
        for (int suns = 0; suns < 9; suns++) {
            ok(SunRules.shelterSpeed(suns) < RUN / 3 && SunRules.shelter(suns) >= 2, "o círculo azul se alcança");
            double away = Math.hypot(SunRules.SHELTER_REACH, SunRules.shelterSpeed(suns) * SunMove.SUN.warning(4, 1));
            ok((SunMove.SUN.warning(4, 1) - SEE) * RUN >= away - SunRules.shelter(suns), "mesmo fugindo de lado");
        }
    }

    private static void shares() {
        // 14 common and 18% of a life of 2000, with armor that takes four fifths: the share gets through whole.
        same(14 * 0.2 + 360, SunRules.landed(374 * 0.2, 374 * 0.8, 14, 360), "armadura não baixa a parte da vida");
        // The skill had already learned half of it.
        same(7 * 0.2 + 180, SunRules.landed(187 * 0.2, 187 * 0.8, 14, 360), "o que a habilidade aprendeu vale para as duas partes");
        same(0, SunRules.landed(0, 0, 14, 360), "anulado é anulado");
        same(5, SunRules.landed(5, 9, 14, 0), "sem parte da vida, é um golpe comum");
        same(180, SunRules.landed(36, 144, 0, 180), "no escudo só sobra parte da vida");
    }

    private static void ending() {
        same(0, SunRules.heat(0.02, -1, 1), "antes do fim não há calor");
        same(0.02, SunRules.heat(0.02, 0, 1), "começa fraco");
        same(0.06, SunRules.heat(0.02, 2400, 1), "e cresce a cada minuto");
        int before = Integer.MAX_VALUE;
        for (int suns = 0; suns < 8; suns++) {
            int wait = SunRules.untilSun(suns, 28, 16, 1);
            ok(wait <= before && wait >= 320, "os sóis se aproximam até o limite");
            before = wait;
        }
    }

    /**
     * How long the fight takes, played by numbers: the same moves, rests, chains, suns and shields. reach is the part of the openings
     * that a player with a sword uses; 0 stands for who shoots from afar all the time.
     */
    private static void fights() {
        System.out.println("duração estimada, em minutos:");
        double[] fastest = new double[3];
        for (int players = 1; players <= 2; players++) {
            fastest[players] = fight("à distância, sem parar, no teto", players, 1000, 5, 0);
            double strong = fight("espada, forte e quase perfeito", players, 1000, 12, 0.9);
            double good = fight("espada, forte e jogando bem", players, 1000, 12, 0.6);
            fight("espada, 12 por golpe, jogando bem", players, 12, 12, 0.6);
            ok(fastest[players] >= 4.6 && strong <= 8 && good >= 5 && good <= 8, "de 5 a 8 minutos para quem joga bem");
        }
        for (double hard : new double[] {0.7, 1.3}) System.out.printf("  dificuldade %.1f: vida %.0f, mordida %.0f%% da vida%n", hard, 3300 * hard, 12 * hard);
    }

    private static double fight(String who, int players, double hit, int every, double reach) {
        double total = 0;
        int tries = 200;
        for (int i = 0; i < tries; i++) total += once(new Random(i), players, hit, every, reach);
        double minutes = total / tries / 1200;
        System.out.printf("  %d jogador(es), %s: %.1f%n", players, who, minutes);
        return minutes;
    }

    private static int once(Random random, int players, double hit, int every, double reach) {
        DamageGate[] gates = new DamageGate[players];
        for (int i = 0; i < players; i++) gates[i] = new DamageGate();
        double most = SunRules.life(3300, 0.9, players, 5), life = most, shield = 0;
        int phase = 1, tick = 0, rest = 0, chain = 0, charges = 0, moveTick = 0, shieldIn = 0, sunIn = 0, suns = 0;
        SunMove move = SunMove.ROAR, last = SunMove.NONE;
        while (tick < 40000) {
            tick++;
            moveTick++;
            shieldIn = Math.max(0, shieldIn - 1);
            sunIn = Math.max(0, sunIn - 1);
            int warning = move.warning(phase, 1);
            boolean open = reach == 0 || switch (move) {
                case NONE, SUN, LEAP -> random.nextInt(4) == 0;
                case CHARGE -> moveTick > warning + 20;
                case RAIN -> moveTick > 14;
                case STUN, SHIELD -> true;
                default -> moveTick > warning;
            };
            if (move != SunMove.ROAR && open && tick % every == 0) {
                for (DamageGate gate : gates) {
                    if (reach > 0 && random.nextDouble() > reach) continue;
                    double each = move == SunMove.STUN ? 18 : 12;
                    float taken = DamageGate.allow((float) hit, 24, gate.room(tick, each));
                    gate.take(taken);
                    if (move == SunMove.SHIELD) shield -= taken;
                    else life = Math.max(SunRules.floor(phase) * most, life - taken);
                }
            }
            if (move != SunMove.SHIELD && life <= SunRules.floor(phase) * most + 1e-6) {
                if (phase == SunRules.PHASES) return tick;
                phase++;
                move = SunMove.ROAR;
                moveTick = 0;
                shieldIn = phase == 3 ? 0 : 600;
                continue;
            }
            if (move == SunMove.SHIELD) {
                if (shield <= 0) move = SunMove.STUN;
                else if (moveTick >= 280) {
                    life = Math.min(SunRules.ceiling(phase) * most, life + 0.08 * most);
                    move = SunMove.NONE;
                    rest = SunRules.rest(phase, 1, tick > 12000);
                } else continue;
                moveTick = 0;
                continue;
            }
            if (move != SunMove.NONE && moveTick <= warning + move.tail + (move == SunMove.CHARGE ? 10 : 0)) continue;
            if (move == SunMove.NONE && --rest > 0) continue;
            moveTick = 0;
            if (move == SunMove.CHARGE && charges > 0) charges--;
            else if (move != SunMove.NONE && !(move.weight > 0 && chain > 0 && random.nextDouble() < SunRules.chainChance(phase))) {
                move = SunMove.NONE;
                rest = SunRules.rest(phase, 1, tick > 12000);
                chain = SunRules.chain(phase);
            } else if (move == SunMove.NONE && phase >= 3 && shieldIn == 0) {
                shieldIn = 800;
                move = SunMove.SHIELD;
                shield = SunRules.life(110, 0.9, players, 5);
            } else if (move == SunMove.NONE && phase == 4 && sunIn == 0) {
                sunIn = SunRules.untilSun(suns++, 28, 16, 1);
                move = SunMove.SUN;
            } else {
                if (move != SunMove.NONE) chain--;
                last = move = random.nextInt(4) == 0 ? SunMove.BITE : SunMove.draw(phase, last, random.nextDouble());
                if (move == SunMove.CHARGE) charges = SunRules.charges(phase, random.nextDouble()) - 1;
            }
        }
        return tick;
    }

    private static void orbs() {
        for (int total : new int[] {24000, 1000, 1, 39, 41, 12345}) {
            int left = total, orb = SunRules.orb(total), count = 0;
            for (; left > 0; count++) left -= Math.min(left, orb);
            ok(left == 0 && count <= SunRules.ORBS, "as orbes somam " + total + " em até " + SunRules.ORBS);
        }
        same(600, SunRules.orb(24000), "cada orbe da primeira vitória");
        same(2 * 12000, 24000, "o dobro do primeiro dragão");
        same(2 * 500, 1000, "o dobro dos outros dragões");
    }

    /** The formula against a draw like the game's. */
    private static void pets() {
        same(0, PetRules.growth(5000, 6000, 0.1, 1), "quem ainda não cresceu");
        same(0.1, PetRules.growth(12000, 6000, 0.1, 1), "dobrou uma vez");
        same(0.3, PetRules.growth(48000, 6000, 0.1, 1), "dobrou três vezes");
        same(1, PetRules.growth(1e12, 6000, 0.1, 1), "o limite vale");
        same(0, PetRules.growth(100, 0, 0.1, 1), "sem EP de nascença não cresce");
        same(33, PetRules.meal(3, 220), "comida pouca cura 15%");
        same(16, PetRules.meal(8, 20), "comida boa cura o dobro do que alimenta");
        same(18000, PetRules.untilMeeting(15, 30, 0), "menor espera");
        same(36000, PetRules.untilMeeting(30, 15, 1), "maior espera, mesmo com os limites trocados");
        same(0, PetRules.side(0, -10), "norte");
        same(2, PetRules.side(10, 1), "leste");
        same(4, PetRules.side(-1, 10), "sul");
        same(7, PetRules.side(-10, -10), "noroeste");
        same(6000, PetRules.goal(18000, 0, 5), "o primeiro encontro vem antes");
        same(18000, PetRules.goal(18000, 1, 5), "do segundo em diante, o tempo sorteado");
        same(18000, PetRules.goal(18000, 0, 0), "primeiro encontro mais cedo desligado");
        double hours = 0;
        for (int i = 0; i < 1000; i++) hours += PetRules.untilMeeting(15, 30, i / 1000.0) / 72000.0;
        ok(1000 / hours > 2.4 && 1000 / hours < 2.9, "encontros por hora andando: " + 1000 / hours);
    }

    private static void spawns() {
        Random random = new Random(11);
        int oneIn = 4, chunks = 4_000_000, groups = 0;
        for (int i = 0; i < chunks; i++) {
            boolean open = random.nextInt(oneIn) == 0;
            while (random.nextFloat() < 0.1F) if (random.nextInt(110) < 2 && open) groups++;
        }
        double want = SunRules.chunksPerGroup(2, 110, oneIn), got = (double) chunks / groups;
        ok(Math.abs(got / want - 1) < 0.05, "um grupo a cada " + want + " chunks, sorteado " + got);
        System.out.printf("bichos pequenos: 1 grupo a cada %.0f chunks do bioma; montarias: %.0f%n", want, SunRules.chunksPerGroup(2, 110, 8));
    }

    private static void same(double want, double got, String what) {
        ok(Math.abs(want - got) < 1e-4, what + ": esperava " + want + ", deu " + got);
    }

    private static void ok(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
